package com.ecommerce.ecommerce_backend.repository;

import com.ecommerce.ecommerce_backend.entity.HomeBanner;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface HomeBannerRepository extends JpaRepository<HomeBanner, Long> {

    // Banners a shopper may see right now. The Pageable only caps the number of rows.
    @Query("SELECT b FROM HomeBanner b " +
            "WHERE b.active = true " +
            "AND (b.startsAt IS NULL OR b.startsAt <= :now) " +
            "AND (b.endsAt IS NULL OR b.endsAt > :now) " +
            "ORDER BY b.displayOrder ASC, b.id DESC")
    List<HomeBanner> findVisible(@Param("now") Instant now, Pageable pageable);

    List<HomeBanner> findAllByOrderByDisplayOrderAscIdDesc();
}
