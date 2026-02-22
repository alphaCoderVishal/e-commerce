package com.resumecommerce.backend.payments;

import com.resumecommerce.backend.payments.dto.WebhookAck;
import com.resumecommerce.backend.payments.dto.WebhookEventRequest;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/payments/webhooks")
public class PaymentWebhookController {

    private final PaymentService paymentService;

    public PaymentWebhookController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/{provider}")
    @Operation(summary = "Handle payment webhooks idempotently")
    public WebhookAck webhook(@PathVariable String provider,
                              @RequestHeader(name = "X-Event-Id", required = false) String eventId,
                              @Valid @RequestBody WebhookEventRequest request) {
        return paymentService.handleWebhook(PaymentProvider.valueOf(provider.toUpperCase()), eventId, request);
    }
}
