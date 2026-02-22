package com.resumecommerce.backend.checkout.dto;

import com.resumecommerce.backend.orders.dto.OrderResponse;
import com.resumecommerce.backend.payments.PaymentProvider;
import com.resumecommerce.backend.payments.PaymentStatus;
import java.util.UUID;

public record CheckoutResponse(
        UUID paymentTransactionId,
        String providerPaymentId,
        PaymentProvider paymentProvider,
        PaymentStatus paymentStatus,
        String nextActionUrl,
        boolean idempotentReplay,
        OrderResponse order) {
}
