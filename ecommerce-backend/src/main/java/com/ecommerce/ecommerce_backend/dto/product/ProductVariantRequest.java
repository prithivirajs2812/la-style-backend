package com.ecommerce.ecommerce_backend.dto.product;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ProductVariantRequest {

    // Present when editing an existing variant, null for a new one.
    private Long id;

    @Size(max = 30, message = "Size cannot exceed 30 characters")
    private String size;

    @Size(max = 40, message = "Color cannot exceed 40 characters")
    private String color;

    @Size(max = 60, message = "SKU cannot exceed 60 characters")
    private String sku;

    @NotNull(message = "Variant stock is required")
    @PositiveOrZero(message = "Variant stock cannot be negative")
    private Integer stock;
}
