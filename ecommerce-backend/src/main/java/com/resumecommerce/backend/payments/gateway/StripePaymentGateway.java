package com.resumecommerce.backend.payments.gateway;

import com.resumecommerce.backend.payments.PaymentProvider;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class StripePaymentGateway implements PaymentGateway {

    @Override
    public PaymentProvider provider() {
        return PaymentProvider.STRIPE;
    }

    @Override
    public GatewayPaymentResponse createPayment(PaymentRequest request) {
        String paymentId = "pi_" + UUID.randomUUID().toString().replace("-", "").substring(0, 24);
        String checkout = "https://checkout.stripe.com/pay/" + paymentId;
        return new GatewayPaymentResponse(paymentId, checkout, true);
    }
}
