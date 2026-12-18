package com.ecommerce.ecommerce_backend.controller;

import com.ecommerce.ecommerce_backend.dto.banner.BannerAdminResponse;
import com.ecommerce.ecommerce_backend.dto.banner.BannerRequest;
import com.ecommerce.ecommerce_backend.service.HomeBannerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/banners")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminBannerController {

    private final HomeBannerService bannerService;

    @GetMapping
    public ResponseEntity<List<BannerAdminResponse>> getAllBanners() {
        return ResponseEntity.ok(bannerService.getAllBanners());
    }

    @PostMapping
    public ResponseEntity<BannerAdminResponse> createBanner(@Valid @RequestBody BannerRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(bannerService.createBanner(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<BannerAdminResponse> updateBanner(
            @PathVariable Long id, @Valid @RequestBody BannerRequest request) {
        return ResponseEntity.ok(bannerService.updateBanner(id, request));
    }

    @PatchMapping("/{id}/active")
    public ResponseEntity<BannerAdminResponse> setActive(
            @PathVariable Long id, @RequestParam boolean value) {
        return ResponseEntity.ok(bannerService.setActive(id, value));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBanner(@PathVariable Long id) {
        bannerService.deleteBanner(id);
        return ResponseEntity.noContent().build();
    }
}
