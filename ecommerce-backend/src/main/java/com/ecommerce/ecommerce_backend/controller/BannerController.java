package com.ecommerce.ecommerce_backend.controller;

import com.ecommerce.ecommerce_backend.dto.banner.BannerResponse;
import com.ecommerce.ecommerce_backend.service.HomeBannerService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.List;

/** Public: the banners currently live on the home page. */
@RestController
@RequestMapping("/api/banners")
@RequiredArgsConstructor
public class BannerController {

    private final HomeBannerService bannerService;

    @GetMapping
    public ResponseEntity<List<BannerResponse>> getVisibleBanners() {
        // Short cache: the home page is the busiest endpoint, and admin edits showing up
        // within half a minute is fine.
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofSeconds(30)).cachePublic())
                .body(bannerService.getVisibleBanners());
    }
}
