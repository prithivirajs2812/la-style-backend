package com.ecommerce.ecommerce_backend.service;

import com.ecommerce.ecommerce_backend.dto.banner.BannerAdminResponse;
import com.ecommerce.ecommerce_backend.dto.banner.BannerRequest;
import com.ecommerce.ecommerce_backend.dto.banner.BannerResponse;
import com.ecommerce.ecommerce_backend.entity.HomeBanner;
import com.ecommerce.ecommerce_backend.exception.BadRequestException;
import com.ecommerce.ecommerce_backend.exception.ResourceNotFoundException;
import com.ecommerce.ecommerce_backend.mapper.HomeBannerMapper;
import com.ecommerce.ecommerce_backend.repository.HomeBannerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class HomeBannerService {

    // A carousel with more slides than this stops being fun to watch.
    static final int MAX_PUBLIC_BANNERS = 8;

    private final HomeBannerRepository bannerRepository;
    private final HomeBannerMapper bannerMapper;

    @Transactional(readOnly = true)
    public List<BannerResponse> getVisibleBanners() {
        return bannerRepository.findVisible(Instant.now(), PageRequest.of(0, MAX_PUBLIC_BANNERS))
                .stream()
                .map(bannerMapper::toPublicResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BannerAdminResponse> getAllBanners() {
        return bannerRepository.findAllByOrderByDisplayOrderAscIdDesc()
                .stream()
                .map(bannerMapper::toAdminResponse)
                .toList();
    }

    @Transactional
    public BannerAdminResponse createBanner(BannerRequest request) {
        validate(request);

        HomeBanner banner = bannerMapper.toEntity(request);
        normalize(banner);
        banner.setActive(request.getActive() == null || request.getActive());

        return bannerMapper.toAdminResponse(bannerRepository.save(banner));
    }

    @Transactional
    public BannerAdminResponse updateBanner(Long id, BannerRequest request) {
        validate(request);

        HomeBanner banner = findOrThrow(id);
        bannerMapper.updateEntityFromRequest(request, banner);
        normalize(banner);
        if (request.getActive() != null) {
            banner.setActive(request.getActive());
        }

        return bannerMapper.toAdminResponse(bannerRepository.save(banner));
    }

    @Transactional
    public BannerAdminResponse setActive(Long id, boolean active) {
        HomeBanner banner = findOrThrow(id);
        banner.setActive(active);
        return bannerMapper.toAdminResponse(bannerRepository.save(banner));
    }

    @Transactional
    public void deleteBanner(Long id) {
        bannerRepository.delete(findOrThrow(id));
    }

    // ---- helpers -------------------------------------------------------------

    private void validate(BannerRequest request) {
        boolean hasText = clean(request.getCtaText()) != null;
        boolean hasLink = clean(request.getCtaLink()) != null;
        if (hasText != hasLink) {
            throw new BadRequestException("Button text and button link must be filled in together");
        }

        if (request.getStartsAt() != null && request.getEndsAt() != null
                && !request.getEndsAt().isAfter(request.getStartsAt())) {
            throw new BadRequestException("End time must be after the start time");
        }
    }

    /** Trims text fields and turns empty strings into null so the UI can test for presence. */
    private void normalize(HomeBanner banner) {
        banner.setTitle(banner.getTitle().trim());
        banner.setSubtitle(clean(banner.getSubtitle()));
        banner.setBadgeText(clean(banner.getBadgeText()));
        banner.setCtaText(clean(banner.getCtaText()));
        banner.setCtaLink(clean(banner.getCtaLink()));
        banner.setImageUrl(clean(banner.getImageUrl()));
    }

    private static String clean(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private HomeBanner findOrThrow(Long id) {
        return bannerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Banner not found with id: " + id));
    }
}
