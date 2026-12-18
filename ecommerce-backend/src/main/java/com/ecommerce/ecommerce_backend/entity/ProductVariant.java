package com.ecommerce.ecommerce_backend.entity;

import jakarta.persistence.*;
import lombok.*;

/**
 * A purchasable option of a product (e.g. size M / colour Black) with its own stock.
 *
 * Variants are never hard-deleted by the seller UI: order history points at them, so a
 * removed variant is retired (active = false, stock = 0) instead.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(
        name = "product_variants",
        uniqueConstraints = @UniqueConstraint(name = "uk_product_variants_sku", columnNames = "sku"),
        indexes = @Index(name = "idx_product_variants_product", columnList = "product_id")
)
public class ProductVariant extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(length = 30)
    private String size;

    @Column(length = 40)
    private String color;

    // Optional seller-facing stock-keeping unit. Unique across the catalogue when set.
    @Column(length = 60)
    private String sku;

    @Column(nullable = false)
    private Integer stock;

    @Builder.Default
    @Column(nullable = false)
    private boolean active = true;

    /** Human-readable option name, e.g. "M / Black", "M" or "Black". */
    public String getLabel() {
        boolean hasSize = size != null && !size.isBlank();
        boolean hasColor = color != null && !color.isBlank();
        if (hasSize && hasColor) return size + " / " + color;
        if (hasSize) return size;
        if (hasColor) return color;
        return "";
    }
}
