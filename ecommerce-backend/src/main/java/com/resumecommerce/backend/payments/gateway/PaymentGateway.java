package com.resumecommerce.backend.payments.gateway;

import com.resumecommerce.backend.payments.PaymentProvider;
import java.math.BigDecimal;
import java.util.UUID;

public interface PaymentGateway {

    PaymentProvider provider();

    GatewayPaymentResponse createPayment(PaymentRequest request);

    record PaymentRequest(UUID orderId,
                          BigDecimal amount,
                          String currency,
                          String idempotencyKey) {
    }

    record GatewayPaymentResponse(String providerPaymentId,
                                  String checkoutUrl,
                                  boolean requiresAction) {
    }
}
