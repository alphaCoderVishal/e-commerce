package com.resumecommerce.backend.inventory.dto;

import jakarta.validation.constraints.NotBlank;

public record InventoryAdjustRequest(
        @NotBlank String variantId,
        int delta) {
}
