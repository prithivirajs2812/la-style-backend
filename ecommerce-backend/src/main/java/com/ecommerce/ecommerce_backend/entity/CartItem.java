package com.ecommerce.ecommerce_backend.entity;

import jakarta.persistence.*;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "cart_items", uniqueConstraints = @UniqueConstraint(columnNames = {"cart_id", "product_id", "variant_id"}))
public class CartItem extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cart_id", nullable = false)
    private Cart cart;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    // Null for products without size/colour options.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "variant_id")
    private ProductVariant variant;

    @Column(nullable = false)
    private Integer quantity;

    // True while the item sits in "Saved for later" — excluded from cart totals
    // and checkout, but still tied to this cart so moving it back is instant.
    @Builder.Default
    @Column(nullable = false)
    private boolean savedForLater = false;

    /**
     * Units that can currently be bought for this line: the chosen variant's stock, or the
     * product's own stock when it has no variants. A line whose variant was retired — or that
     * predates the product getting variants — reports 0 so it can't be checked out.
     */
    public int availableStock() {
        if (variant != null) {
            return variant.isActive() ? variant.getStock() : 0;
        }
        return product.hasActiveVariants() ? 0 : product.getStock();
    }
}
