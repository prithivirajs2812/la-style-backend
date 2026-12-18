// src/main/java/com/ecommerce/ecommerce_backend/repository/OrderStatusHistoryRepository.java
package com.ecommerce.ecommerce_backend.repository;

import com.ecommerce.ecommerce_backend.entity.OrderStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OrderStatusHistoryRepository extends JpaRepository<OrderStatusHistory, Long> {
    List<OrderStatusHistory> findByOrder_IdOrderByCreatedAtAscIdAsc(Long orderId);
}
