package com.resumecommerce.backend.checkout;

import com.resumecommerce.backend.checkout.dto.CheckoutRequest;
import com.resumecommerce.backend.checkout.dto.CheckoutResponse;
import com.resumecommerce.backend.common.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/checkout")
public class CheckoutController {

    private final CheckoutService checkoutService;

    public CheckoutController(CheckoutService checkoutService) {
        this.checkoutService = checkoutService;
    }

    @PostMapping
    @Operation(summary = "Checkout cart and create order")
    public CheckoutResponse checkout(@AuthenticationPrincipal UserPrincipal principal,
                                     @RequestHeader(name = "Idempotency-Key", required = false) String idempotencyKey,
                                     @Valid @RequestBody CheckoutRequest request) {
        return checkoutService.checkout(principal.getId(), idempotencyKey, request);
    }
}
