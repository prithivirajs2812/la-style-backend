// src/main/java/com/ecommerce/ecommerce_backend/mapper/SellerMapper.java
package com.ecommerce.ecommerce_backend.mapper;

import com.ecommerce.ecommerce_backend.dto.seller.SellerResponse;
import com.ecommerce.ecommerce_backend.entity.Seller;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface SellerMapper {

    SellerResponse toResponse(Seller seller);
}