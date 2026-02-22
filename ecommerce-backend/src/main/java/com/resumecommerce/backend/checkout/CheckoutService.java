package com.resumecommerce.backend.checkout;

import com.resumecommerce.backend.cart.CartService;
import com.resumecommerce.backend.cart.CartState;
import com.resumecommerce.backend.checkout.dto.CheckoutRequest;
import com.resumecommerce.backend.checkout.dto.CheckoutResponse;
import com.resumecommerce.backend.common.exception.BusinessException;
import com.resumecommerce.backend.inventory.InventoryService;
import com.resumecommerce.backend.orders.OrderEntity;
import com.resumecommerce.backend.orders.OrderItemEntity;
import com.resumecommerce.backend.orders.OrderRepository;
import com.resumecommerce.backend.orders.OrderService;
import com.resumecommerce.backend.orders.OrderStatus;
import com.resumecommerce.backend.payments.PaymentService;
import com.resumecommerce.backend.payments.PaymentStatus;
import com.resumecommerce.backend.payments.PaymentTransactionEntity;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CheckoutService {

    private static final Logger log = LoggerFactory.getLogger(CheckoutService.class);

    private final CartService cartService;
    private final OrderRepository orderRepository;
    private final OrderService orderService;
    private final InventoryService inventoryService;
    private final PaymentService paymentService;
    private final Counter checkoutAttempts;
    private final Counter checkoutSuccess;
    private final Counter checkoutFailure;

    public CheckoutService(CartService cartService,
                           OrderRepository orderRepository,
                           OrderService orderService,
                           InventoryService inventoryService,
                           PaymentService paymentService,
                           MeterRegistry meterRegistry) {
        this.cartService = cartService;
        this.orderRepository = orderRepository;
        this.orderService = orderService;
        this.inventoryService = inventoryService;
        this.paymentService = paymentService;
        this.checkoutAttempts = meterRegistry.counter("checkout_attempt_total");
        this.checkoutSuccess = meterRegistry.counter("checkout_success_total");
        this.checkoutFailure = meterRegistry.counter("checkout_failure_total");
    }

    @Transactional
    public CheckoutResponse checkout(UUID userId, String idempotencyKey, CheckoutRequest request) {
        checkoutAttempts.increment();
        try {
            String normalizedKey = normalizeIdempotencyKey(idempotencyKey);
            if (normalizedKey != null) {
                OrderEntity existing = orderRepository.findByUserIdAndIdempotencyKey(userId, normalizedKey).orElse(null);
                if (existing != null) {
                    log.info("Idempotent replay for userId={} key={}", userId, normalizedKey);
                    PaymentTransactionEntity payment = paymentService.findByOrderId(existing.getId());
                    checkoutSuccess.increment();
                    return toCheckoutResponse(existing, payment, true);
                }
            }

            List<CartState.CartItem> cartItems = cartService.getCartItems(userId);
            if (cartItems.isEmpty()) {
                throw new BusinessException("Cart is empty", HttpStatus.BAD_REQUEST);
            }

            ensureSingleCurrency(cartItems);
            OrderEntity order = new OrderEntity();
            order.setUserId(userId);
            order.setStatus(OrderStatus.PENDING_PAYMENT);
            order.setPaymentStatus(PaymentStatus.PENDING);
            order.setPaymentProvider(request.paymentProvider());
            order.setCurrency(cartItems.get(0).getCurrency());
            order.setIdempotencyKey(normalizedKey);

            BigDecimal total = BigDecimal.ZERO;
            List<InventoryService.ReservationRequest> reservations = new ArrayList<>();

            for (CartState.CartItem cartItem : cartItems) {
                BigDecimal lineTotal = cartItem.getUnitPrice().multiply(BigDecimal.valueOf(cartItem.getQuantity()));
                total = total.add(lineTotal);

                OrderItemEntity item = new OrderItemEntity();
                item.setVariantId(cartItem.getVariantId());
                item.setSku(cartItem.getSku());
                item.setName(cartItem.getName());
                item.setQuantity(cartItem.getQuantity());
                item.setUnitPrice(cartItem.getUnitPrice());
                item.setLineTotal(lineTotal);
                order.addItem(item);

                reservations.add(new InventoryService.ReservationRequest(cartItem.getVariantId(), cartItem.getQuantity()));
            }

            order.setTotalAmount(total);
            OrderEntity persisted = orderRepository.save(order);
            log.info("Created order orderId={} userId={} amount={} currency={}", persisted.getId(), userId, total, order.getCurrency());
            inventoryService.reserve(persisted.getId(), reservations);

            PaymentTransactionEntity payment = paymentService.createPaymentForOrder(
                    persisted,
                    request.paymentProvider(),
                    normalizedKey != null ? normalizedKey : persisted.getId().toString()
            );

            persisted.setPaymentStatus(payment.getStatus());
            if (payment.getStatus() == PaymentStatus.SUCCESS) {
                persisted.setStatus(OrderStatus.PAID);
            }
            orderRepository.save(persisted);
            log.info("Payment initialized orderId={} paymentTxId={} status={}", persisted.getId(), payment.getId(), payment.getStatus());

            cartService.clearCart(userId);
            checkoutSuccess.increment();
            return toCheckoutResponse(persisted, payment, false);
        } catch (RuntimeException ex) {
            checkoutFailure.increment();
            throw ex;
        }
    }

    private CheckoutResponse toCheckoutResponse(OrderEntity order,
                                                PaymentTransactionEntity payment,
                                                boolean replay) {
        return new CheckoutResponse(
                payment.getId(),
                payment.getProviderPaymentId(),
                payment.getProvider(),
                payment.getStatus(),
                payment.getProviderPaymentId() == null ? null : providerCheckoutUrl(payment),
                replay,
                orderService.toResponse(order)
        );
    }

    private String providerCheckoutUrl(PaymentTransactionEntity payment) {
        return switch (payment.getProvider()) {
            case STRIPE -> "https://checkout.stripe.com/pay/" + payment.getProviderPaymentId();
            case RAZORPAY -> "https://api.razorpay.com/v1/checkout/embedded?payment_id=" + payment.getProviderPaymentId();
        };
    }

    private void ensureSingleCurrency(List<CartState.CartItem> items) {
        String currency = items.get(0).getCurrency();
        boolean mixed = items.stream().anyMatch(item -> !currency.equals(item.getCurrency()));
        if (mixed) {
            throw new BusinessException("Mixed currencies in cart are not supported", HttpStatus.BAD_REQUEST);
        }
    }

    private String normalizeIdempotencyKey(String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return null;
        }
        if (idempotencyKey.length() > 120) {
            throw new BusinessException("Idempotency key too long", HttpStatus.BAD_REQUEST);
        }
        return idempotencyKey.trim();
    }
}
