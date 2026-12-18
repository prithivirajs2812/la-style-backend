// CartItemMapper.java
package com.ecommerce.ecommerce_backend.mapper;

import com.ecommerce.ecommerce_backend.dto.cart.CartItemResponse;
import com.ecommerce.ecommerce_backend.entity.CartItem;
import org.mapstruct.Mapping;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface CartItemMapper {

    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "variantId", source = "variant.id")
    @Mapping(target = "variantLabel", expression = "java(cartItem.getVariant() != null ? cartItem.getVariant().getLabel() : null)")
    @Mapping(target = "productTitle", source = "product.title")
    @Mapping(target = "productImage", source = "product.image")
    @Mapping(target = "unitPrice", expression = "java(cartItem.getProduct().getEffectivePrice())")
    @Mapping(target = "originalPrice", source = "product.price")
    @Mapping(target = "discountPercent", source = "product.discountPercent")
    @Mapping(target = "availableStock", expression = "java(cartItem.availableStock())")
    @Mapping(target = "subtotal", ignore = true)
    CartItemResponse toResponse(CartItem cartItem);
}