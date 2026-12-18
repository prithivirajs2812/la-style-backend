package com.ecommerce.ecommerce_backend.repository.projection;

/** Average star rating and review count for one product (used to decorate product lists). */
public interface ProductRatingStat {
    Long getProductId();
    Double getAverageRating();
    Long getReviewCount();
}
