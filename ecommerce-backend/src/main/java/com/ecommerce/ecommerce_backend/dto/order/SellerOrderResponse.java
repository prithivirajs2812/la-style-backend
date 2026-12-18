// src/main/java/com/ecommerce/ecommerce_backend/dto/order/SellerOrderResponse.java
package com.ecommerce.ecommerce_backend.dto.order;

import com.ecommerce.ecommerce_backend.Enum.OrderStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SellerOrderResponse {
    private Long id;
    private OrderStatus status;
    private List<OrderItemResponse> items;     // only this seller's items
    private BigDecimal sellerSubtotal;          // sum of only this seller's line totals
    private BigDecimal orderTotalAmount;        // full order total, shown for context only
    private LocalDateTime createdAt;
}