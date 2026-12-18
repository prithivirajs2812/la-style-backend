package com.ecommerce.ecommerce_backend.dto.product;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PriceRangeResponse {
    private BigDecimal min;
    private BigDecimal max;
}
