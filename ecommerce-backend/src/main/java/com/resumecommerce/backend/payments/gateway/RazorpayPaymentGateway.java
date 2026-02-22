package com.resumecommerce.backend.payments.gateway;

import com.resumecommerce.backend.payments.PaymentProvider;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class RazorpayPaymentGateway implements PaymentGateway {

    @Override
    public PaymentProvider provider() {
        return PaymentProvider.RAZORPAY;
    }

    @Override
    public GatewayPaymentResponse createPayment(PaymentRequest request) {
        String paymentId = "pay_" + UUID.randomUUID().toString().replace("-", "").substring(0, 20);
        String checkout = "https://api.razorpay.com/v1/checkout/embedded?payment_id=" + paymentId;
        return new GatewayPaymentResponse(paymentId, checkout, true);
    }
}
