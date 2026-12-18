// ProductResponse.java
package com.ecommerce.ecommerce_backend.dto.product;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductResponse {
    private Long id;
    private String title;
    private String description;
    private BigDecimal price;
    private BigDecimal discountPercent;
    private BigDecimal effectivePrice;
    private Integer stock;
    private String image;
    private Long categoryId;
    private String categoryName;
    private Long sellerId;
    private String sellerName;
    private LocalDateTime createdAt;
    // ProductResponse.java — add
    private List<String> images;
    // Active options only. Empty for products without size/colour choices.
    private List<ProductVariantResponse> variants;

    /** Mean star rating rounded to one decimal; null when the product has no reviews yet. */
    private Double averageRating;

    /** Number of reviews (0 when none). */
    private Long reviewCount;
}