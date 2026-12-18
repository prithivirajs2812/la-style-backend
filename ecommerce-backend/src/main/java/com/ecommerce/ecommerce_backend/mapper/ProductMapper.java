// ProductMapper.java
package com.ecommerce.ecommerce_backend.mapper;

import com.ecommerce.ecommerce_backend.dto.product.ProductCreateRequest;
import com.ecommerce.ecommerce_backend.dto.product.ProductResponse;
import com.ecommerce.ecommerce_backend.dto.product.ProductUpdateRequest;
import com.ecommerce.ecommerce_backend.dto.product.ProductVariantResponse;
import com.ecommerce.ecommerce_backend.entity.Product;
import com.ecommerce.ecommerce_backend.entity.ProductVariant;
import org.mapstruct.*;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Mapper(componentModel = "spring")
public interface ProductMapper {

    @Mapping(target = "categoryId", source = "category.id")
    @Mapping(target = "categoryName", source = "category.name")
    @Mapping(target = "sellerId", source = "seller.id")
    @Mapping(target = "sellerName", source = "seller.businessName")
    @Mapping(target = "effectivePrice", expression = "java(product.getEffectivePrice())")
    @Mapping(target = "images", expression = "java(resolveGalleryImages(product))")
    @Mapping(target = "variants", expression = "java(resolveVariants(product))")
    @Mapping(target = "averageRating", ignore = true) // filled in by ProductService from one grouped query
    @Mapping(target = "reviewCount", ignore = true)
    ProductResponse toResponse(Product product);

    @Mapping(target = "category", ignore = true)
    @Mapping(target = "seller", ignore = true)
    @Mapping(target = "images", ignore = true)
    @Mapping(target = "variants", ignore = true)
    Product toEntity(ProductCreateRequest request);

    @Mapping(target = "category", ignore = true)
    @Mapping(target = "seller", ignore = true)
    @Mapping(target = "images", ignore = true)
    @Mapping(target = "variants", ignore = true)
    void updateEntityFromRequest(ProductUpdateRequest request, @MappingTarget Product product);

    ProductVariantResponse toVariantResponse(ProductVariant variant);

    // Only active options are exposed; retired ones stay in the DB for order history.
    default List<ProductVariantResponse> resolveVariants(Product product) {
        if (product.getVariants() == null) {
            return new ArrayList<>();
        }
        return product.getVariants().stream()
                .filter(ProductVariant::isActive)
                .map(this::toVariantResponse)
                .toList();
    }

    // Builds the gallery shown on the product page: the cover image always comes
    // first, followed by the extra gallery images. Blanks and duplicates are removed.
    // Returns a plain list (never Hibernate's lazy collection) so it is safe to
    // serialise after the transaction has closed.
    default List<String> resolveGalleryImages(Product product) {
        Set<String> ordered = new LinkedHashSet<>();

        String cover = product.getImage();
        if (cover != null && !cover.isBlank()) {
            ordered.add(cover.trim());
        }
        if (product.getImages() != null) {
            for (String url : product.getImages()) {
                if (url != null && !url.isBlank()) {
                    ordered.add(url.trim());
                }
            }
        }
        return new ArrayList<>(ordered);
    }
}