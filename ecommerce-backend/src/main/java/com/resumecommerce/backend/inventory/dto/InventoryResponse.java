package com.resumecommerce.backend.inventory.dto;

import java.time.Instant;

public record InventoryResponse(
        String variantId,
        int availableQty,
        int reservedQty,
        Instant updatedAt) {
}
