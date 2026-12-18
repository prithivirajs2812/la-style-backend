package com.ecommerce.ecommerce_backend.repository;

import com.ecommerce.ecommerce_backend.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.ecommerce.ecommerce_backend.repository.projection.ProductRatingStat;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {

    Page<Review> findByProduct_Id(Long productId, Pageable pageable);

    boolean existsByProduct_IdAndUser_Id(Long productId, Long userId);

    Optional<Review> findByIdAndUser_Id(Long reviewId, Long userId);

    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.product.id = :productId")
    Double findAverageRatingByProductId(Long productId);

    /** One grouped query for a whole page of products, so listing them never costs one query per product. */
    @Query("SELECT r.product.id AS productId, AVG(r.rating) AS averageRating, COUNT(r) AS reviewCount " +
           "FROM Review r WHERE r.product.id IN :productIds GROUP BY r.product.id")
    List<ProductRatingStat> findRatingStatsByProductIds(@Param("productIds") Collection<Long> productIds);
}
