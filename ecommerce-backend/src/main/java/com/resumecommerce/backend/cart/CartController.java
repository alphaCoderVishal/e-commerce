package com.resumecommerce.backend.cart;

import com.resumecommerce.backend.cart.dto.AddCartItemRequest;
import com.resumecommerce.backend.cart.dto.CartResponse;
import com.resumecommerce.backend.cart.dto.UpdateCartItemRequest;
import com.resumecommerce.backend.common.security.UserPrincipal;
import com.resumecommerce.backend.common.web.ApiMessage;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    @Operation(summary = "Get cart")
    public CartResponse getCart(@AuthenticationPrincipal UserPrincipal principal) {
        return cartService.getCart(principal.getId());
    }

    @PostMapping("/items")
    @Operation(summary = "Add cart item")
    public CartResponse addItem(@AuthenticationPrincipal UserPrincipal principal,
                                @Valid @RequestBody AddCartItemRequest request) {
        return cartService.addItem(principal.getId(), request);
    }

    @PutMapping("/items/{variantId}")
    @Operation(summary = "Update cart item quantity")
    public CartResponse updateItem(@AuthenticationPrincipal UserPrincipal principal,
                                   @PathVariable String variantId,
                                   @Valid @RequestBody UpdateCartItemRequest request) {
        return cartService.updateItem(principal.getId(), variantId, request);
    }

    @DeleteMapping("/items/{variantId}")
    @Operation(summary = "Remove item from cart")
    public CartResponse removeItem(@AuthenticationPrincipal UserPrincipal principal,
                                   @PathVariable String variantId) {
        return cartService.removeItem(principal.getId(), variantId);
    }

    @DeleteMapping("/clear")
    @Operation(summary = "Clear cart")
    public ApiMessage clearCart(@AuthenticationPrincipal UserPrincipal principal) {
        cartService.clearCart(principal.getId());
        return new ApiMessage("Cart cleared");
    }
}
