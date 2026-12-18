// src/main/java/com/ecommerce/ecommerce_backend/dto/seller/SellerRegistrationRequest.java
package com.ecommerce.ecommerce_backend.dto.seller;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class SellerRegistrationRequest {

    @NotBlank(message = "Business name is required")
    @Size(max = 150)
    private String businessName;

    @NotBlank(message = "GST number is required")
    @Size(max = 20)
    private String gstNumber;

    @Size(max = 300)
    private String address;
}