package com.resumecommerce.backend.payments;

import com.resumecommerce.backend.common.exception.BusinessException;
import com.resumecommerce.backend.common.security.UserPrincipal;
import com.resumecommerce.backend.orders.OrderRepository;
import com.resumecommerce.backend.orders.dto.OrderResponse;
import com.resumecommerce.backend.orders.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final PaymentService paymentService;
    private final OrderRepository orderRepository;
    private final OrderService orderService;

    public PaymentController(PaymentService paymentService,
                             OrderRepository orderRepository,
                             OrderService orderService) {
        this.paymentService = paymentService;
        this.orderRepository = orderRepository;
        this.orderService = orderService;
    }

    @GetMapping("/orders/{orderId}")
    @Operation(summary = "Get payment transaction for order")
    public PaymentTransactionView getTransaction(@AuthenticationPrincipal UserPrincipal principal,
                                                 @PathVariable UUID orderId) {
        var order = orderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException("Order not found", HttpStatus.NOT_FOUND));
        if (!order.getUserId().equals(principal.getId())) {
            throw new BusinessException("Order not found", HttpStatus.NOT_FOUND);
        }

        PaymentTransactionEntity tx = paymentService.findByOrderId(orderId);
        OrderResponse orderResponse = orderService.toResponse(order);
        return new PaymentTransactionView(
                tx.getId(),
                tx.getProvider(),
                tx.getProviderPaymentId(),
                tx.getStatus(),
                tx.getAmount(),
                tx.getCurrency(),
                tx.getCreatedAt(),
                tx.getUpdatedAt(),
                orderResponse
        );
    }

    public record PaymentTransactionView(
            UUID id,
            PaymentProvider provider,
            String providerPaymentId,
            PaymentStatus status,
            java.math.BigDecimal amount,
            String currency,
            java.time.Instant createdAt,
            java.time.Instant updatedAt,
            OrderResponse order) {
    }
}
