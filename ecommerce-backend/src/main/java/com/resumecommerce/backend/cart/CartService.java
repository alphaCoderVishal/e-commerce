package com.resumecommerce.backend.cart;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.resumecommerce.backend.cart.dto.AddCartItemRequest;
import com.resumecommerce.backend.cart.dto.CartItemResponse;
import com.resumecommerce.backend.cart.dto.CartResponse;
import com.resumecommerce.backend.cart.dto.UpdateCartItemRequest;
import com.resumecommerce.backend.catalog.CatalogService;
import com.resumecommerce.backend.common.exception.BusinessException;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class CartService {

    private static final Duration CART_TTL = Duration.ofDays(30);

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final CatalogService catalogService;

    public CartService(StringRedisTemplate redisTemplate,
                       ObjectMapper objectMapper,
                       CatalogService catalogService) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.catalogService = catalogService;
    }

    public CartResponse getCart(UUID userId) {
        return toResponse(readCart(userId));
    }

    public CartResponse addItem(UUID userId, AddCartItemRequest request) {
        CartState state = readCart(userId);
        CatalogService.VariantLookup variant = catalogService.getVariant(request.variantId());

        CartState.CartItem item = state.getItems().getOrDefault(request.variantId(), new CartState.CartItem());
        item.setVariantId(request.variantId());
        item.setSku(variant.sku());
        item.setName(variant.variantName());
        item.setUnitPrice(variant.price());
        item.setCurrency(variant.currency());
        item.setQuantity(item.getQuantity() + request.quantity());

        state.getItems().put(request.variantId(), item);
        writeCart(userId, state);
        return toResponse(state);
    }

    public CartResponse updateItem(UUID userId, String variantId, UpdateCartItemRequest request) {
        CartState state = readCart(userId);
        CartState.CartItem item = state.getItems().get(variantId);
        if (item == null) {
            throw new BusinessException("Item not found in cart", HttpStatus.NOT_FOUND);
        }

        item.setQuantity(request.quantity());
        writeCart(userId, state);
        return toResponse(state);
    }

    public CartResponse removeItem(UUID userId, String variantId) {
        CartState state = readCart(userId);
        state.getItems().remove(variantId);
        writeCart(userId, state);
        return toResponse(state);
    }

    public void clearCart(UUID userId) {
        redisTemplate.delete(redisKey(userId));
    }

    public List<CartState.CartItem> getCartItems(UUID userId) {
        return new ArrayList<>(readCart(userId).getItems().values());
    }

    private CartState readCart(UUID userId) {
        String raw = redisTemplate.opsForValue().get(redisKey(userId));
        if (raw == null || raw.isBlank()) {
            return new CartState();
        }

        try {
            return objectMapper.readValue(raw, CartState.class);
        } catch (JsonProcessingException e) {
            throw new BusinessException("Failed to parse cart state", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    private void writeCart(UUID userId, CartState state) {
        try {
            String raw = objectMapper.writeValueAsString(state);
            redisTemplate.opsForValue().set(redisKey(userId), raw, CART_TTL);
        } catch (JsonProcessingException e) {
            throw new BusinessException("Failed to persist cart state", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    private String redisKey(UUID userId) {
        return "cart:" + userId;
    }

    private CartResponse toResponse(CartState state) {
        List<CartItemResponse> items = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;
        int totalItems = 0;
        String currency = null;

        for (Map.Entry<String, CartState.CartItem> entry : state.getItems().entrySet()) {
            CartState.CartItem item = entry.getValue();
            BigDecimal lineTotal = item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
            items.add(new CartItemResponse(
                    item.getVariantId(),
                    item.getSku(),
                    item.getName(),
                    item.getUnitPrice(),
                    item.getQuantity(),
                    lineTotal,
                    item.getCurrency()
            ));
            totalAmount = totalAmount.add(lineTotal);
            totalItems += item.getQuantity();
            if (currency == null) {
                currency = item.getCurrency();
            } else if (!currency.equals(item.getCurrency())) {
                currency = "MIXED";
            }
        }

        return new CartResponse(items, totalItems, totalAmount, currency == null ? "USD" : currency);
    }
}
