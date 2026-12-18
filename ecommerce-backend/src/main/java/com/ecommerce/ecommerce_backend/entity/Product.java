// Product.java
package com.ecommerce.ecommerce_backend.entity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.BatchSize;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "products")
// Product.java — add this field


public class Product extends BaseEntity {

    @Column(nullable = false)
    private String title;

    @Column(length = 2000)
    private String description;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    private Integer stock;

    @Column(length = 2000)
    private String image;

    // Null or 0 = no active discount. 0-90 = percent off.
    @Column(precision = 5, scale = 2)
    private BigDecimal discountPercent;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "seller_id", nullable = false)
    private Seller seller;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    // Not persisted — computed on read. This is the price actually charged;
    // cart/checkout must use this, never `price` directly, once a discount exists.
    public BigDecimal getEffectivePrice() {
        if (discountPercent == null || discountPercent.compareTo(BigDecimal.ZERO) <= 0) {
            return price;
        }
        BigDecimal multiplier = BigDecimal.ONE.subtract(
                discountPercent.divide(BigDecimal.valueOf(100))
        );
        return price.multiply(multiplier).setScale(2, RoundingMode.HALF_UP);
    }

    // Purchasable options (size/colour). When a product has active variants, `stock` above is
    // kept equal to the sum of their stock so listings, filters and dashboards keep working.
    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    @BatchSize(size = 50)
    @Builder.Default
    private List<ProductVariant> variants = new ArrayList<>();

    public boolean hasActiveVariants() {
        return variants != null && variants.stream().anyMatch(ProductVariant::isActive);
    }

    // Product.java — add this field
    @ElementCollection
    @CollectionTable(name = "product_images", joinColumns = @JoinColumn(name = "product_id"))
    @Column(name = "image_url", length = 2000)
    @OrderColumn(name = "display_order")
    @BatchSize(size = 50)
    @Builder.Default
    private List<String> images = new ArrayList<>();
}