package com.ecommerce.ecommerce_backend.repository;

import com.ecommerce.ecommerce_backend.entity.CouponRedemption;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface CouponRedemptionRepository extends JpaRepository<CouponRedemption, Long> {

    boolean existsByCoupon_IdAndUser_Id(Long couponId, Long userId);

    // Frees the coupon again when the order that used it is cancelled.
    @Modifying(flushAutomatically = true)
    @Query("DELETE FROM CouponRedemption r WHERE r.order.id = :orderId")
    int deleteByOrderId(@Param("orderId") Long orderId);
}