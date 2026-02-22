package com.resumecommerce.backend.orders.dto;

import com.resumecommerce.backend.orders.OrderStatus;
import com.resumecommerce.backend.payments.PaymentProvider;
import com.resumecommerce.backend.payments.PaymentStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderResponse(
        UUID orderId,
        OrderStatus status,
        PaymentStatus paymentStatus,
        PaymentProvider paymentProvider,
        BigDecimal totalAmount,
        String currency,
        List<OrderItemResponse> items,
        Instant createdAt,
        Instant updatedAt) {
}
