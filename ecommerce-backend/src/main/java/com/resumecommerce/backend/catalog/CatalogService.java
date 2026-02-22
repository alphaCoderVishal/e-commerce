package com.resumecommerce.backend.catalog;

import com.resumecommerce.backend.catalog.dto.CatalogProductRequest;
import com.resumecommerce.backend.catalog.dto.CatalogProductResponse;
import com.resumecommerce.backend.catalog.dto.CatalogVariantResponse;
import com.resumecommerce.backend.common.exception.BusinessException;
import com.resumecommerce.backend.common.web.PagedResponse;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class CatalogService {

    private final CatalogProductRepository repository;

    public CatalogService(CatalogProductRepository repository) {
        this.repository = repository;
    }

    @Cacheable(cacheNames = "catalog-products", key = "'list:' + #page + ':' + #size + ':' + #search + ':' + #category")
    public PagedResponse<CatalogProductResponse> listProducts(int page, int size, String search, String category) {
        Pageable pageable = PageRequest.of(page, size);
        Page<CatalogProduct> result;

        if (search != null && !search.isBlank()) {
            result = repository.searchActiveProducts(search, pageable);
        } else if (category != null && !category.isBlank()) {
            result = repository.findByCategory(category, pageable);
        } else {
            result = repository.findByActiveTrue(pageable);
        }

        List<CatalogProductResponse> items = result.getContent().stream().map(this::toResponse).toList();
        return new PagedResponse<>(items, result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Cacheable(cacheNames = "catalog-products", key = "'detail:' + #productId")
    public CatalogProductResponse getProduct(String productId) {
        CatalogProduct product = repository.findById(productId)
                .orElseThrow(() -> new BusinessException("Product not found", HttpStatus.NOT_FOUND));

        if (!product.isActive()) {
            throw new BusinessException("Product not available", HttpStatus.NOT_FOUND);
        }

        return toResponse(product);
    }

    @CacheEvict(cacheNames = "catalog-products", allEntries = true)
    public CatalogProductResponse createProduct(CatalogProductRequest request) {
        if (repository.existsBySlug(request.slug())) {
            throw new BusinessException("Slug already exists", HttpStatus.CONFLICT);
        }

        CatalogProduct product = new CatalogProduct();
        apply(request, product, true);
        return toResponse(repository.save(product));
    }

    @CacheEvict(cacheNames = "catalog-products", allEntries = true)
    public CatalogProductResponse updateProduct(String productId, CatalogProductRequest request) {
        CatalogProduct product = repository.findById(productId)
                .orElseThrow(() -> new BusinessException("Product not found", HttpStatus.NOT_FOUND));

        if (!product.getSlug().equals(request.slug()) && repository.existsBySlug(request.slug())) {
            throw new BusinessException("Slug already exists", HttpStatus.CONFLICT);
        }

        apply(request, product, false);
        return toResponse(repository.save(product));
    }

    @CacheEvict(cacheNames = "catalog-products", allEntries = true)
    public void deactivateProduct(String productId) {
        CatalogProduct product = repository.findById(productId)
                .orElseThrow(() -> new BusinessException("Product not found", HttpStatus.NOT_FOUND));
        product.setActive(false);
        product.setUpdatedAt(Instant.now());
        repository.save(product);
    }

    public VariantLookup getVariant(String variantId) {
        CatalogProduct product = repository.findActiveProductByVariantId(variantId)
                .orElseThrow(() -> new BusinessException("Variant not found", HttpStatus.NOT_FOUND));

        return product.getVariants().stream()
                .filter(variant -> variant.getVariantId().equals(variantId) && variant.isEnabled())
                .findFirst()
                .map(variant -> new VariantLookup(
                        product.getId(),
                        product.getName(),
                        variant.getVariantId(),
                        variant.getSku(),
                        variant.getName(),
                        variant.getPrice(),
                        variant.getCurrency()
                ))
                .orElseThrow(() -> new BusinessException("Variant is not active", HttpStatus.BAD_REQUEST));
    }

    private void apply(CatalogProductRequest request, CatalogProduct product, boolean isCreate) {
        Instant now = Instant.now();
        product.setSlug(request.slug());
        product.setName(request.name());
        product.setDescription(request.description());
        product.setBrand(request.brand());
        product.setActive(request.active());
        product.setCategories(request.categories() == null ? List.of() : request.categories());
        product.setAttributes(request.attributes());

        List<CatalogProduct.Variant> variants = new ArrayList<>();
        request.variants().forEach(input -> {
            CatalogProduct.Variant variant = new CatalogProduct.Variant();
            variant.setVariantId((input.variantId() == null || input.variantId().isBlank())
                    ? UUID.randomUUID().toString()
                    : input.variantId());
            variant.setSku(input.sku());
            variant.setName(input.name());
            variant.setPrice(input.price());
            variant.setCurrency(input.currency());
            variant.setEnabled(input.enabled());
            variant.setAttributes(input.attributes());
            variants.add(variant);
        });

        product.setVariants(variants);
        if (isCreate) {
            product.setCreatedAt(now);
        }
        product.setUpdatedAt(now);
    }

    private CatalogProductResponse toResponse(CatalogProduct product) {
        List<CatalogVariantResponse> variants = product.getVariants().stream()
                .map(v -> new CatalogVariantResponse(v.getVariantId(), v.getSku(), v.getName(), v.getPrice(), v.getCurrency(), v.isEnabled(), v.getAttributes()))
                .toList();

        return new CatalogProductResponse(
                product.getId(),
                product.getSlug(),
                product.getName(),
                product.getDescription(),
                product.getBrand(),
                product.isActive(),
                product.getCategories(),
                product.getAttributes(),
                variants,
                product.getCreatedAt(),
                product.getUpdatedAt()
        );
    }

    public record VariantLookup(
            String productId,
            String productName,
            String variantId,
            String sku,
            String variantName,
            java.math.BigDecimal price,
            String currency) {
    }
}
