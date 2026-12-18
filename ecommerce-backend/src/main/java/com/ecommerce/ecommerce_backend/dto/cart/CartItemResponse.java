// CartItemResponse.java
package com.ecommerce.ecommerce_backend.dto.cart;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartItemResponse {
    private Long id;
    private Long productId;
    private Long variantId;
    private String variantLabel;   // e.g. "M / Black", null when the product has no options
    private String productTitle;
    private String productImage;
    private BigDecimal unitPrice;       // effective (discounted) price — what they pay
    private BigDecimal originalPrice;   // pre-discount price — for strikethrough display
    private BigDecimal discountPercent;
    private Integer quantity;
    private BigDecimal subtotal;
    private Integer availableStock;
    private boolean savedForLater;
}