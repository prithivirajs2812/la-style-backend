package com.ecommerce.ecommerce_backend.service;

import com.ecommerce.ecommerce_backend.Enum.BannerEffect;
import com.ecommerce.ecommerce_backend.Enum.BannerTheme;
import com.ecommerce.ecommerce_backend.dto.banner.BannerAdminResponse;
import com.ecommerce.ecommerce_backend.dto.banner.BannerRequest;
import com.ecommerce.ecommerce_backend.entity.HomeBanner;
import com.ecommerce.ecommerce_backend.exception.BadRequestException;
import com.ecommerce.ecommerce_backend.exception.ResourceNotFoundException;
import com.ecommerce.ecommerce_backend.mapper.HomeBannerMapper;
import com.ecommerce.ecommerce_backend.repository.HomeBannerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HomeBannerServiceTest {

    @Mock private HomeBannerRepository bannerRepository;

    private HomeBannerService service;

    @BeforeEach
    void setUp() {
        HomeBannerMapper mapper = Mappers.getMapper(HomeBannerMapper.class);
        service = new HomeBannerService(bannerRepository, mapper);
    }

    private BannerRequest validRequest() {
        BannerRequest r = new BannerRequest();
        r.setTitle("  Diwali Sale  ");
        r.setSubtitle("   ");
        r.setBadgeText("50% OFF");
        r.setCtaText("Shop now");
        r.setCtaLink("/shop?onSale=true");
        r.setTheme(BannerTheme.SUNSET);
        r.setEffect(BannerEffect.CONFETTI);
        return r;
    }

    @Test
    void createBanner_trimsText_turnsBlanksIntoNull_andDefaultsToActive() {
        when(bannerRepository.save(any(HomeBanner.class))).thenAnswer(inv -> inv.getArgument(0));

        BannerAdminResponse response = service.createBanner(validRequest());

        assertThat(response.getTitle()).isEqualTo("Diwali Sale");
        assertThat(response.getSubtitle()).isNull();
        assertThat(response.isActive()).isTrue();
        assertThat(response.getTheme()).isEqualTo(BannerTheme.SUNSET);
    }

    @Test
    void createBanner_canSaveADraft() {
        when(bannerRepository.save(any(HomeBanner.class))).thenAnswer(inv -> inv.getArgument(0));
        BannerRequest request = validRequest();
        request.setActive(false);

        assertThat(service.createBanner(request).isActive()).isFalse();
    }

    @Test
    void createBanner_rejectsButtonTextWithoutLink() {
        BannerRequest request = validRequest();
        request.setCtaLink("  ");

        assertThatThrownBy(() -> service.createBanner(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("together");
        verify(bannerRepository, never()).save(any());
    }

    @Test
    void createBanner_rejectsEndBeforeStart() {
        BannerRequest request = validRequest();
        Instant now = Instant.now();
        request.setStartsAt(now.plus(2, ChronoUnit.DAYS));
        request.setEndsAt(now.plus(1, ChronoUnit.DAYS));

        assertThatThrownBy(() -> service.createBanner(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("End time");
    }

    @Test
    void updateBanner_keepsActiveFlag_whenRequestOmitsIt() {
        HomeBanner existing = HomeBanner.builder().title("Old").active(false).build();
        existing.setId(7L);
        when(bannerRepository.findById(7L)).thenReturn(Optional.of(existing));
        when(bannerRepository.save(any(HomeBanner.class))).thenAnswer(inv -> inv.getArgument(0));

        BannerAdminResponse response = service.updateBanner(7L, validRequest());

        assertThat(response.getTitle()).isEqualTo("Diwali Sale");
        assertThat(response.isActive()).isFalse();
    }

    @Test
    void setActive_andDelete_throwNotFound_forUnknownId() {
        when(bannerRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.setActive(99L, true)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.deleteBanner(99L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getVisibleBanners_capsTheNumberOfSlides() {
        when(bannerRepository.findVisible(any(Instant.class), any(Pageable.class))).thenReturn(List.of());

        service.getVisibleBanners();

        ArgumentCaptor<Pageable> page = ArgumentCaptor.forClass(Pageable.class);
        verify(bannerRepository).findVisible(any(Instant.class), page.capture());
        assertThat(page.getValue().getPageSize()).isEqualTo(HomeBannerService.MAX_PUBLIC_BANNERS);
    }
}
