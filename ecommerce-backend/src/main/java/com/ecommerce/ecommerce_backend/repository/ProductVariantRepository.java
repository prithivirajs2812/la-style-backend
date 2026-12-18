package com.ecommerce.ecommerce_backend.repository;

import com.ecommerce.ecommerce_backend.entity.ProductVariant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ProductVariantRepository extends JpaRepository<ProductVariant, Long> {

    Optional<ProductVariant> findBySku(String sku);

    // Atomic, race-safe decrement — same pattern as ProductRepository.decrementStock.
    @Modifying(clearAutomatically = true)
    @Query("UPDATE ProductVariant v SET v.stock = v.stock - :quantity " +
            "WHERE v.id = :variantId AND v.active = true AND v.stock >= :quantity")
    int decrementStock(@Param("variantId") Long variantId, @Param("quantity") Integer quantity);

    // Restock after cancel/return. Retired variants (active = false) are left at 0 so they can't
    // come back to life; callers use the returned row count to know whether anything was restored.
    @Modifying(flushAutomatically = true)
    @Query("UPDATE ProductVariant v SET v.stock = v.stock + :quantity " +
            "WHERE v.id = :variantId AND v.active = true")
    int incrementStock(@Param("variantId") Long variantId, @Param("quantity") Integer quantity);
}
