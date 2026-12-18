package com.ecommerce.ecommerce_backend.dto.cart;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class AddCartItemRequest {

    @NotNull(message = "Product id is required")
    private Long productId;

    // Required when the product has size/colour options, must be omitted otherwise.
    private Long variantId;

    @NotNull(message = "Quantity is required")
    @Positive(message = "Quantity must be at least 1")
    private Integer quantity;
}