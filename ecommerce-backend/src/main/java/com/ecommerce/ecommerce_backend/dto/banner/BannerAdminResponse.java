package com.ecommerce.ecommerce_backend.dto.banner;

import com.ecommerce.ecommerce_backend.Enum.BannerEffect;
import com.ecommerce.ecommerce_backend.Enum.BannerTheme;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BannerAdminResponse {
    private Long id;
    private String title;
    private String subtitle;
    private String badgeText;
    private String ctaText;
    private String ctaLink;
    private String imageUrl;
    private BannerTheme theme;
    private BannerEffect effect;
    private Instant startsAt;
    private Instant endsAt;
    private int displayOrder;
    private boolean active;
    private LocalDateTime createdAt;
}
