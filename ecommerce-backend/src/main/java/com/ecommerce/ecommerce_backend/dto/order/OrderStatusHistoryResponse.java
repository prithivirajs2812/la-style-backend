// src/main/java/com/ecommerce/ecommerce_backend/dto/order/OrderStatusHistoryResponse.java
package com.ecommerce.ecommerce_backend.dto.order;

import com.ecommerce.ecommerce_backend.Enum.OrderStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderStatusHistoryResponse {
    private OrderStatus status;
    private LocalDateTime changedAt;
}
