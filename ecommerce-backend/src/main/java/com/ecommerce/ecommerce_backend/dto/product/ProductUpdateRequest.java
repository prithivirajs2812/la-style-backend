package com.ecommerce.ecommerce_backend.dto.product;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class ProductUpdateRequest {

    @NotBlank
    @Size(max = 200)
    private String title;

    @Size(max = 2000)
    private String description;

    @NotNull
    @Positive
    private BigDecimal price;

    @NotNull
    @PositiveOrZero
    private Integer stock;


    @Size(max = 2000, message = "Image URL is too long")
    private String image;

    @NotNull
    private Long categoryId;

    // ProductUpdateRequest.java — same addition
    @DecimalMin(value = "0.0", message = "Discount cannot be negative")
    @DecimalMax(value = "90.0", message = "Discount cannot exceed 90%")
    private BigDecimal discountPercent;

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
