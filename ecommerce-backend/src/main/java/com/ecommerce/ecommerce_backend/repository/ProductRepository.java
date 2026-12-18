package com.ecommerce.ecommerce_backend.repository;

import com.ecommerce.ecommerce_backend.dto.product.PriceRangeResponse;
import com.ecommerce.ecommerce_backend.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    boolean existsByIdAndSeller_User_Id(Long productId, Long userId);


    Page<Product> findByCategory_Id(Long categoryId, Pageable pageable);

    Page<Product> findBySeller_Id(Long sellerId, Pageable pageable);

    Page<Product> findByTitleContainingIgnoreCase(String keyword, Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.stock > 0 AND " +
            "(:categoryId IS NULL OR p.category.id = :categoryId) AND " +
            "(:minPrice IS NULL OR p.price >= :minPrice) AND " +
            "(:maxPrice IS NULL OR p.price <= :maxPrice)")

    Page<Product> searchProducts(
            @Param("categoryId") Long categoryId,
            @Param("minPrice") java.math.BigDecimal minPrice,
            @Param("maxPrice") java.math.BigDecimal maxPrice,
            Pageable pageable
    );

    @Modifying(clearAutomatically = true)
    @Query("UPDATE Product p SET p.stock = p.stock - :quantity WHERE p.id = :productId AND p.stock >= :quantity")
    int decrementStock(@Param("productId") Long productId, @Param("quantity") Integer quantity);

    // Puts units back after a cancellation/return. No clearAutomatically on purpose: the order
    // being processed is still in use after this runs, and clearing would detach it.
    @Modifying(flushAutomatically = true)
    @Query("UPDATE Product p SET p.stock = p.stock + :quantity WHERE p.id = :productId")
    int incrementStock(@Param("productId") Long productId, @Param("quantity") Integer quantity);

    long countBySeller_Id(Long sellerId);

    long count(); // inherited

    @Query("SELECT p FROM Product p WHERE p.stock > 0 AND p.discountPercent IS NOT NULL AND p.discountPercent > 0 ORDER BY p.discountPercent DESC")
    Page<Product> findDeals(Pageable pageable);

    // Bounds for the storefront price slider: lowest effective (post-discount) price
    // and highest list price across products that are in stock.
    @Query("SELECT new com.ecommerce.ecommerce_backend.dto.product.PriceRangeResponse(" +
            "MIN(p.price * (100 - COALESCE(p.discountPercent, 0)) / 100), MAX(p.price)) " +
            "FROM Product p WHERE p.stock > 0")
    PriceRangeResponse findPriceRange();

}
