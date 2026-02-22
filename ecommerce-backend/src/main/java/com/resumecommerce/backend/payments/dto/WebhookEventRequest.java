package com.resumecommerce.backend.payments.dto;

import jakarta.validation.constraints.NotBlank;

public record WebhookEventRequest(
        String providerPaymentId,
        String orderId,
        @NotBlank String status,
        String eventType) {
}
