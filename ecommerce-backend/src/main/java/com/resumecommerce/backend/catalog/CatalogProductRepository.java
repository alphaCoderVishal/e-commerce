package com.resumecommerce.backend.catalog;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import java.util.Optional;

public interface CatalogProductRepository extends MongoRepository<CatalogProduct, String> {

    boolean existsBySlug(String slug);

    @Query("{ 'active': true, '$or': [ {'name': { $regex: ?0, $options: 'i' }}, {'brand': { $regex: ?0, $options: 'i' }} ] }")
    Page<CatalogProduct> searchActiveProducts(String search, Pageable pageable);

    @Query("{ 'active': true, 'categories': ?0 }")
    Page<CatalogProduct> findByCategory(String category, Pageable pageable);

    Page<CatalogProduct> findByActiveTrue(Pageable pageable);

    @Query("{ 'active': true, 'variants.variantId': ?0 }")
    Optional<CatalogProduct> findActiveProductByVariantId(String variantId);
}
