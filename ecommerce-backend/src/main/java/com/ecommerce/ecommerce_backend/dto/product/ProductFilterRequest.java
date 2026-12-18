package com.ecommerce.ecommerce_backend.dto.product;

import lombok.Data;

import java.math.BigDecimal;

/** Query-string filters for GET /api/products/filter. All fields are optional. */
@Data
public class ProductFilterRequest {
    private String q;
    private Long categoryId;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private Double minRating;
    private boolean inStock;
    private boolean onSale;
    /** newest | price_asc | price_desc | discount | rating */
    private String sortBy;
    private int page = 0;
    private int size = 12;
}
