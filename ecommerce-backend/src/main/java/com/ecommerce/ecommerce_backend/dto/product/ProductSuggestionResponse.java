package com.ecommerce.ecommerce_backend.dto.product;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProductSuggestionResponse {
    private Long id;
    private String title;
    private String image;
}
