package com.resumecommerce.backend.catalog;

import com.resumecommerce.backend.catalog.dto.CatalogProductRequest;
import com.resumecommerce.backend.catalog.dto.CatalogProductResponse;
import com.resumecommerce.backend.common.web.ApiMessage;
import com.resumecommerce.backend.common.web.PagedResponse;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/catalog/products")
public class CatalogController {

    private final CatalogService catalogService;

    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping
    @Operation(summary = "List active products with pagination and filters")
    public PagedResponse<CatalogProductResponse> listProducts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category) {
        return catalogService.listProducts(page, size, search, category);
    }

    @GetMapping("/{productId}")
    @Operation(summary = "Get single product")
    public CatalogProductResponse getProduct(@PathVariable String productId) {
        return catalogService.getProduct(productId);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create product and variants")
    public CatalogProductResponse createProduct(@Valid @RequestBody CatalogProductRequest request) {
        return catalogService.createProduct(request);
    }

    @PutMapping("/{productId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update product and variants")
    public CatalogProductResponse updateProduct(@PathVariable String productId,
                                                @Valid @RequestBody CatalogProductRequest request) {
        return catalogService.updateProduct(productId, request);
    }

    @DeleteMapping("/{productId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Deactivate product")
    public ApiMessage deactivate(@PathVariable String productId) {
        catalogService.deactivateProduct(productId);
        return new ApiMessage("Product deactivated");
    }
}
