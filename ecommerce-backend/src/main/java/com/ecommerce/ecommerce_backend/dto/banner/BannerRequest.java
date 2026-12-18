package com.ecommerce.ecommerce_backend.dto.banner;

import com.ecommerce.ecommerce_backend.Enum.BannerEffect;
import com.ecommerce.ecommerce_backend.Enum.BannerTheme;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.time.Instant;

@Data
public class BannerRequest {

    // In-app path ("/shop") or absolute http(s) URL. "//host" (protocol-relative) and
    // schemes such as javascript: are rejected on purpose.
    private static final String LINK_PATTERN = "^(/(?!/)\\S*|https?://\\S+)$";

    @NotBlank(message = "Title is required")
    @Size(max = 80, message = "Title cannot exceed 80 characters")
    private String title;

    @Size(max = 200, message = "Subtitle cannot exceed 200 characters")
    private String subtitle;

    @Size(max = 30, message = "Badge text cannot exceed 30 characters")
    private String badgeText;

    @Size(max = 30, message = "Button text cannot exceed 30 characters")
    private String ctaText;

    @Size(max = 300, message = "Button link cannot exceed 300 characters")
    @Pattern(regexp = LINK_PATTERN, message = "Button link must start with / or http(s)://")
    private String ctaLink;

    @Size(max = 500, message = "Image URL cannot exceed 500 characters")
    @Pattern(regexp = LINK_PATTERN, message = "Image URL must start with / or http(s)://")
    private String imageUrl;

    @NotNull(message = "Theme is required")
    private BannerTheme theme;

    @NotNull(message = "Effect is required")
    private BannerEffect effect;

    private Instant startsAt;

    private Instant endsAt;

    @Min(value = 0, message = "Order cannot be negative")
    @Max(value = 9999, message = "Order cannot exceed 9999")
    private int displayOrder;

    // Optional: omitted = active. Send false to save a draft.
    private Boolean active;
}
