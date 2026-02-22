package com.resumecommerce.backend.catalog.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;

public record CatalogProductRequest(
        @NotBlank @Size(max = 120) String slug,
        @NotBlank @Size(max = 180) String name,
        @Size(max = 2000) String description,
        @Size(max = 120) String brand,
        boolean active,
        List<String> categories,
        Map<String, String> attributes,
        @Valid @NotEmpty List<CatalogVariantRequest> variants) {
}
