package com.ecommerce.ecommerce_backend.repository;

import com.ecommerce.ecommerce_backend.entity.Order;
import com.ecommerce.ecommerce_backend.Enum.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    Page<Order> findByUser_Id(Long userId, Pageable pageable);

    Page<Order> findByStatus(OrderStatus status, Pageable pageable);

    Page<Order> findByUser_IdAndStatus(Long userId, OrderStatus status, Pageable pageable);

    Optional<Order> findByIdAndUser_Id(Long orderId, Long userId);

    // Row lock (SELECT ... FOR UPDATE). Status changes that restock inventory take this first so
    // two simultaneous cancels (customer + seller, double click) can't both restore the stock.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Order o WHERE o.id = :id")
    Optional<Order> findByIdForUpdate(@Param("id") Long id);



    // OrderRepository.java — add this query
    @Query("SELECT DISTINCT o FROM Order o JOIN o.items oi WHERE oi.product.seller.id = :sellerId ORDER BY o.createdAt DESC")
    Page<Order> findOrdersContainingSellerProducts(@Param("sellerId") Long sellerId, Pageable pageable);
}