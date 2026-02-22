package com.resumecommerce.backend.payments;

import com.resumecommerce.backend.common.exception.BusinessException;
import com.resumecommerce.backend.inventory.InventoryService;
import com.resumecommerce.backend.orders.OrderEntity;
import com.resumecommerce.backend.orders.OrderRepository;
import com.resumecommerce.backend.orders.OrderStatus;
import com.resumecommerce.backend.payments.dto.WebhookAck;
import com.resumecommerce.backend.payments.dto.WebhookEventRequest;
import com.resumecommerce.backend.payments.gateway.PaymentGateway;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentTransactionRepository paymentTransactionRepository;
    private final ProcessedWebhookRepository processedWebhookRepository;
    private final OrderRepository orderRepository;
    private final InventoryService inventoryService;
    private final Map<PaymentProvider, PaymentGateway> gatewayByProvider;

    public PaymentService(PaymentTransactionRepository paymentTransactionRepository,
                          ProcessedWebhookRepository processedWebhookRepository,
                          OrderRepository orderRepository,
                          InventoryService inventoryService,
                          List<PaymentGateway> paymentGateways) {
        this.paymentTransactionRepository = paymentTransactionRepository;
        this.processedWebhookRepository = processedWebhookRepository;
        this.orderRepository = orderRepository;
        this.inventoryService = inventoryService;
        this.gatewayByProvider = paymentGateways.stream().collect(Collectors.toMap(PaymentGateway::provider, Function.identity()));
    }

    @Transactional
    public PaymentTransactionEntity createPaymentForOrder(OrderEntity order,
                                                          PaymentProvider provider,
                                                          String idempotencyKey) {
        PaymentGateway gateway = gatewayByProvider.get(provider);
        if (gateway == null) {
            throw new BusinessException("Payment provider not configured", HttpStatus.BAD_REQUEST);
        }

        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            var existing = paymentTransactionRepository.findByProviderAndIdempotencyKey(provider, idempotencyKey);
            if (existing.isPresent()) {
                return existing.get();
            }
        }

        PaymentTransactionEntity tx = new PaymentTransactionEntity();
        tx.setOrderId(order.getId());
        tx.setProvider(provider);
        tx.setAmount(order.getTotalAmount());
        tx.setCurrency(order.getCurrency());
        tx.setIdempotencyKey(idempotencyKey);
        tx.setStatus(PaymentStatus.PENDING);

        PaymentGateway.GatewayPaymentResponse gatewayResponse = gateway.createPayment(
                new PaymentGateway.PaymentRequest(order.getId(), order.getTotalAmount(), order.getCurrency(), idempotencyKey)
        );

        tx.setProviderPaymentId(gatewayResponse.providerPaymentId());
        tx.setStatus(gatewayResponse.requiresAction() ? PaymentStatus.REQUIRES_ACTION : PaymentStatus.SUCCESS);
        PaymentTransactionEntity saved = paymentTransactionRepository.save(tx);

        if (saved.getStatus() == PaymentStatus.SUCCESS) {
            markPaymentSuccess(order.getId());
        }

        return saved;
    }

    @Transactional
    public WebhookAck handleWebhook(PaymentProvider provider,
                                    String eventId,
                                    WebhookEventRequest request) {
        if (eventId == null || eventId.isBlank()) {
            throw new BusinessException("Event id is required for idempotency", HttpStatus.BAD_REQUEST);
        }

        if (processedWebhookRepository.existsByProviderAndEventId(provider, eventId)) {
            return new WebhookAck(false, true, "Duplicate webhook ignored");
        }

        ProcessedWebhookEntity processed = new ProcessedWebhookEntity();
        processed.setProvider(provider);
        processed.setEventId(eventId);
        processed.setPayloadHash(hash(provider.name() + "|" + eventId + "|" + request.status() + "|" + request.providerPaymentId()));
        processedWebhookRepository.save(processed);

        PaymentTransactionEntity tx = resolveTransaction(provider, request);
        if (tx == null) {
            log.warn("Webhook event={} provider={} could not be mapped to transaction", eventId, provider);
            return new WebhookAck(false, false, "Webhook recorded but payment transaction not found");
        }

        PaymentStatus targetStatus = parseWebhookStatus(request.status());
        tx.setStatus(targetStatus);
        paymentTransactionRepository.save(tx);

        if (targetStatus == PaymentStatus.SUCCESS) {
            markPaymentSuccess(tx.getOrderId());
            return new WebhookAck(true, false, "Payment marked as success");
        }

        if (targetStatus == PaymentStatus.FAILED) {
            markPaymentFailed(tx.getOrderId());
            return new WebhookAck(true, false, "Payment marked as failed");
        }

        return new WebhookAck(true, false, "Webhook processed");
    }

    @Transactional
    public void markPaymentSuccess(UUID orderId) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException("Order not found", HttpStatus.NOT_FOUND));

        if (order.getPaymentStatus() == PaymentStatus.SUCCESS) {
            return;
        }

        order.setPaymentStatus(PaymentStatus.SUCCESS);
        order.setStatus(OrderStatus.PAID);
        orderRepository.save(order);
        inventoryService.commitReservation(order.getId());
    }

    @Transactional
    public void markPaymentFailed(UUID orderId) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException("Order not found", HttpStatus.NOT_FOUND));

        if (order.getPaymentStatus() == PaymentStatus.FAILED) {
            return;
        }

        order.setPaymentStatus(PaymentStatus.FAILED);
        order.setStatus(OrderStatus.FAILED);
        orderRepository.save(order);
        inventoryService.releaseReservation(order.getId());
    }

    public PaymentTransactionEntity findByOrderId(UUID orderId) {
        return paymentTransactionRepository.findByOrderId(orderId)
                .orElseThrow(() -> new BusinessException("Payment transaction not found", HttpStatus.NOT_FOUND));
    }

    private PaymentTransactionEntity resolveTransaction(PaymentProvider provider, WebhookEventRequest request) {
        if (request.providerPaymentId() != null && !request.providerPaymentId().isBlank()) {
            return paymentTransactionRepository.findByProviderAndProviderPaymentId(provider, request.providerPaymentId()).orElse(null);
        }

        if (request.orderId() != null && !request.orderId().isBlank()) {
            try {
                UUID orderId = UUID.fromString(request.orderId());
                return paymentTransactionRepository.findByOrderId(orderId).orElse(null);
            } catch (IllegalArgumentException ex) {
                throw new BusinessException("Invalid orderId in webhook", HttpStatus.BAD_REQUEST);
            }
        }

        return null;
    }

    private PaymentStatus parseWebhookStatus(String value) {
        String normalized = value.trim().toUpperCase();
        return switch (normalized) {
            case "SUCCESS", "PAID", "CAPTURED" -> PaymentStatus.SUCCESS;
            case "FAILED", "FAILURE" -> PaymentStatus.FAILED;
            case "PENDING" -> PaymentStatus.PENDING;
            case "REQUIRES_ACTION", "AUTHORIZED" -> PaymentStatus.REQUIRES_ACTION;
            default -> throw new BusinessException("Unsupported webhook status: " + value, HttpStatus.BAD_REQUEST);
        };
    }

    private String hash(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (Exception e) {
            throw new BusinessException("Failed to hash webhook payload", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}
