// src/main/java/com/ecommerce/ecommerce_backend/dto/seller/SellerResponse.java
package com.ecommerce.ecommerce_backend.dto.seller;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SellerResponse {
    private Long id;
    private String businessName;
    private String gstNumber;
    private String address;
    private boolean verified;
}