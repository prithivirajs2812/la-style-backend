package com.ecommerce.ecommerce_backend.entity;

import com.ecommerce.ecommerce_backend.Enum.BannerEffect;
import com.ecommerce.ecommerce_backend.Enum.BannerTheme;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * A promotional slide in the big animated banner on the home page. Managed by admins.
 *
 * A banner is shown to shoppers only while active = true AND now is inside the optional
 * [startsAt, endsAt) window. endsAt also drives the countdown timer on the slide.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "home_banners", indexes = @Index(name = "idx_home_banners_active_order", columnList = "active, displayOrder"))
public class HomeBanner extends BaseEntity {

    @Column(nullable = false, length = 80)
    private String title;

    @Column(length = 200)
    private String subtitle;

    // Short sticker text, e.g. "50% OFF" or "NEW".
    @Column(length = 30)
    private String badgeText;

    @Column(length = 30)
    private String ctaText;

    // Either an in-app path ("/shop?categoryId=3") or an absolute http(s) URL.
    @Column(length = 300)
    private String ctaLink;

    @Column(length = 500)
    private String imageUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private BannerTheme theme = BannerTheme.BERRY;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private BannerEffect effect = BannerEffect.CONFETTI;

    // Instants (not LocalDateTime) so the countdown is correct in every viewer's timezone.
    private Instant startsAt;

    private Instant endsAt;

    // Lower numbers appear first.
    @Column(nullable = false)
    private int displayOrder;

    @Column(nullable = false)
    @Builder.Default
    private boolean active = true;
}
