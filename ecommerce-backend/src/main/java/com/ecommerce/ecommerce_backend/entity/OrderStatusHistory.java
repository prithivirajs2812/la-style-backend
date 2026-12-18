// src/main/java/com/ecommerce/ecommerce_backend/entity/OrderStatusHistory.java
package com.ecommerce.ecommerce_backend.entity;

import com.ecommerce.ecommerce_backend.Enum.OrderStatus;
import jakarta.persistence.*;
import lombok.*;

/** One row each time an order enters a status. {@code createdAt} (from BaseEntity) is the moment. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "order_status_history", indexes = @Index(name = "idx_osh_order", columnList = "order_id"))
public class OrderStatusHistory extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status;
}
