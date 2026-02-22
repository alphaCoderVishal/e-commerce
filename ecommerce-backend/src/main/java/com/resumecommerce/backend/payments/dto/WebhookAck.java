package com.resumecommerce.backend.payments.dto;

public record WebhookAck(
        boolean processed,
        boolean duplicate,
        String message) {
}
