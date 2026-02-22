package com.resumecommerce.backend.payments;

public enum PaymentStatus {
    PENDING,
    REQUIRES_ACTION,
    SUCCESS,
    FAILED,
    REFUNDED
}
