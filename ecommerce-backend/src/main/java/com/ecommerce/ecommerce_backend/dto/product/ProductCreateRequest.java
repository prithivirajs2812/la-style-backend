package com.ecommerce.ecommerce_backend.dto.product;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class ProductCreateRequest {

    @NotBlank(message = "Title is required")
    @Size(max = 200)
    private String title;

    @Size(max = 2000)
    private String description;

    @NotNull(message = "Price is required")
    @Positive(message = "Price must be greater than zero")
    private BigDecimal price;

    @NotNull(message = "Stock is required")
    @PositiveOrZero(message = "Stock cannot be negative")
    private Integer stock;

    @Size(max = 2000, message = "Image URL is too long")
    private String image;

    @NotNull(message = "Category is required")
    private Long categoryId;

    // ProductCreateRequest.java — add this field
    @DecimalMin(value = "0.0", message = "Discount cannot be negative")
    @DecimalMax(value = "90.0", message = "Discount cannot exceed 90%")
    private BigDecimal discountPercent;

    // ProductCreateRequest.java / ProductUpdateRequest.java — add
    @Size(max = 8, message = "You can add up to 8 gallery images")
    private List<
            @NotBlank(message = "Gallery image URL cannot be blank")
            @Size(max = 2000, message = "Image URL is too long")
                    String> images;

    // Optional size/colour options. null = leave existing variants untouched (update only);
    // when non-empty, the product's stock is derived from the variants.
    @Valid
    @Size(max = 60, message = "You can add up to 60 variants")
    private List<ProductVariantRequest> variants;
}
