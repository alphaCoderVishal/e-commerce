package com.resumecommerce.backend.checkout.dto;

import com.resumecommerce.backend.payments.PaymentProvider;
import jakarta.validation.constraints.NotNull;

public record CheckoutRequest(
        @NotNull PaymentProvider paymentProvider) {
}
