package com.ecommerce.ecommerce_backend.mapper;

import com.ecommerce.ecommerce_backend.dto.banner.BannerAdminResponse;
import com.ecommerce.ecommerce_backend.dto.banner.BannerRequest;
import com.ecommerce.ecommerce_backend.dto.banner.BannerResponse;
import com.ecommerce.ecommerce_backend.entity.HomeBanner;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface HomeBannerMapper {

    BannerResponse toPublicResponse(HomeBanner banner);

    BannerAdminResponse toAdminResponse(HomeBanner banner);

    @Mapping(target = "active", ignore = true)
    HomeBanner toEntity(BannerRequest request);

    @Mapping(target = "active", ignore = true)
    void updateEntityFromRequest(BannerRequest request, @MappingTarget HomeBanner banner);
}
