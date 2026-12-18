package com.ecommerce.ecommerce_backend.repository;

import com.ecommerce.ecommerce_backend.entity.CartItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    List<CartItem> findByCart_Id(Long cartId);

    // One cart line per (product, variant) pair.
    Optional<CartItem> findByCart_IdAndProduct_IdAndVariantIsNull(Long cartId, Long productId);

    Optional<CartItem> findByCart_IdAndProduct_IdAndVariant_Id(Long cartId, Long productId, Long variantId);

    void deleteByCart_IdAndProduct_Id(Long cartId, Long productId);

    Optional<CartItem> findByIdAndCart_User_Id(Long itemId, Long userId);

    void deleteAllByCart_Id(Long cartId);

    void deleteByCart_IdAndSavedForLaterFalse(Long cartId);
}