// src/test/java/com/ecommerce/ecommerce_backend/service/OrderServiceTest.java
package com.ecommerce.ecommerce_backend.service;

import com.ecommerce.ecommerce_backend.Enum.OrderStatus;
import com.ecommerce.ecommerce_backend.Enum.PaymentStatus;
import com.ecommerce.ecommerce_backend.dto.order.CheckoutRequest;
import com.ecommerce.ecommerce_backend.dto.order.OrderStatusUpdateRequest;
import com.ecommerce.ecommerce_backend.dto.order.OrderResponse;
import com.ecommerce.ecommerce_backend.entity.*;
import com.ecommerce.ecommerce_backend.exception.BadRequestException;
import com.ecommerce.ecommerce_backend.exception.ResourceNotFoundException;
import com.ecommerce.ecommerce_backend.mapper.OrderMapper;
import com.ecommerce.ecommerce_backend.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock private OrderRepository orderRepository;
    @Mock private CartRepository cartRepository;
    @Mock private CartItemRepository cartItemRepository;
    @Mock private ProductRepository productRepository;
    @Mock private AddressRepository addressRepository;
    @Mock private UserRepository userRepository;
    @Mock private OrderMapper orderMapper;
    @Mock private CouponService couponService;
    @Mock private CouponRedemptionRepository couponRedemptionRepository;
    @Mock private SellerRepository sellerRepository;
    @Mock private OrderItemRepository orderItemRepository;
    @Mock private NotificationService notificationService;
    @Mock private ProductVariantRepository productVariantRepository;
    @Mock private OrderStatusHistoryRepository orderStatusHistoryRepository;

    private OrderService orderService;

    private User user;
    private Address address;
    private Cart cart;
    private Product product;
    private CartItem cartItem;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(
                orderRepository, cartRepository, cartItemRepository, productRepository,
                addressRepository, userRepository, orderMapper, couponService,
                couponRedemptionRepository, sellerRepository, orderItemRepository, notificationService,
                productVariantRepository, orderStatusHistoryRepository
        );

        user = User.builder().email("buyer@example.com").build();
        user.setId(1L);

        address = Address.builder().user(user).build();
        address.setId(10L);

        Seller seller = Seller.builder().build();
        seller.setId(20L);

        product = Product.builder()
                .title("Test Jersey")
                .price(BigDecimal.valueOf(1000))
                .stock(5)
                .seller(seller)
                .build();
        product.setId(100L);

        cart = Cart.builder().user(user).build();
        cart.setId(5L);

        cartItem = CartItem.builder().cart(cart).product(product).quantity(2).build();
        cartItem.setId(50L);
    }

    @Test
    void checkout_succeedsAndDecrementsStock_whenStockIsSufficient() {
        CheckoutRequest request = new CheckoutRequest();
        request.setAddressId(10L);
        request.setPaymentMethod("COD");

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(cartRepository.findByUser_Id(1L)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCart_Id(5L)).thenReturn(List.of(cartItem));
        when(addressRepository.findById(10L)).thenReturn(Optional.of(address));
        when(productRepository.decrementStock(100L, 2)).thenReturn(1);
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            o.setId(999L);
            return o;
        });
        when(orderMapper.toResponse(any(Order.class))).thenReturn(OrderResponse.builder().id(999L).build());

        OrderResponse response = orderService.checkout(1L, request);

        assertThat(response.getId()).isEqualTo(999L);
        verify(productRepository).decrementStock(100L, 2);
        verify(cartItemRepository).deleteAllByCart_Id(5L);
        verify(notificationService).create(eq(user), contains("999"), eq("ORDER_PLACED"));

        ArgumentCaptor<OrderStatusHistory> history = ArgumentCaptor.forClass(OrderStatusHistory.class);
        verify(orderStatusHistoryRepository).save(history.capture());
        assertThat(history.getValue().getStatus()).isEqualTo(OrderStatus.PENDING);
    }

    @Test
    void checkout_throwsBadRequest_whenStockInsufficient() {
        CheckoutRequest request = new CheckoutRequest();
        request.setAddressId(10L);
        request.setPaymentMethod("COD");

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(cartRepository.findByUser_Id(1L)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCart_Id(5L)).thenReturn(List.of(cartItem));
        when(addressRepository.findById(10L)).thenReturn(Optional.of(address));
        when(productRepository.decrementStock(100L, 2)).thenReturn(0);

        assertThatThrownBy(() -> orderService.checkout(1L, request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("no longer has enough stock");

        verify(orderRepository, never()).save(any());
    }

    @Test
    void checkout_throwsBadRequest_whenCartIsEmpty() {
        CheckoutRequest request = new CheckoutRequest();
        request.setAddressId(10L);
        request.setPaymentMethod("COD");

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(cartRepository.findByUser_Id(1L)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCart_Id(5L)).thenReturn(List.of());

        assertThatThrownBy(() -> orderService.checkout(1L, request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("cart is empty");
    }

    // ---- variants --------------------------------------------------------------------

    private ProductVariant addVariantToProductAndCart(int variantStock) {
        ProductVariant variant = ProductVariant.builder()
                .product(product).size("M").color("Black").stock(variantStock).build();
        variant.setId(200L);
        product.getVariants().add(variant);
        cartItem.setVariant(variant);
        return variant;
    }

    private void stubCheckoutBasics() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(cartRepository.findByUser_Id(1L)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCart_Id(5L)).thenReturn(List.of(cartItem));
        when(addressRepository.findById(10L)).thenReturn(Optional.of(address));
    }

    private CheckoutRequest codRequest() {
        CheckoutRequest request = new CheckoutRequest();
        request.setAddressId(10L);
        request.setPaymentMethod("COD");
        return request;
    }

    @Test
    void checkout_decrementsVariantAndProductStock_andSnapshotsLabel_forVariantLine() {
        addVariantToProductAndCart(3);
        stubCheckoutBasics();
        when(productVariantRepository.decrementStock(200L, 2)).thenReturn(1);
        when(productRepository.decrementStock(100L, 2)).thenReturn(1);
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            o.setId(999L);
            return o;
        });
        when(orderMapper.toResponse(any(Order.class))).thenReturn(OrderResponse.builder().id(999L).build());

        orderService.checkout(1L, codRequest());

        verify(productVariantRepository).decrementStock(200L, 2);
        verify(productRepository).decrementStock(100L, 2);

        ArgumentCaptor<Order> saved = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository, atLeastOnce()).save(saved.capture());
        OrderItem line = saved.getAllValues().get(0).getItems().get(0);
        assertThat(line.getVariantLabel()).isEqualTo("M / Black");
        assertThat(line.getVariant().getId()).isEqualTo(200L);
    }

    @Test
    void checkout_throwsBadRequest_whenVariantStockInsufficient() {
        addVariantToProductAndCart(1);
        stubCheckoutBasics();
        when(productVariantRepository.decrementStock(200L, 2)).thenReturn(0);

        assertThatThrownBy(() -> orderService.checkout(1L, codRequest()))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("M / Black")
                .hasMessageContaining("no longer has enough stock");

        verify(productRepository, never()).decrementStock(anyLong(), anyInt());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void checkout_rejectsLineWithoutVariant_whenProductNowHasVariants() {
        // The cart line was added before the seller introduced size/colour options.
        ProductVariant variant = ProductVariant.builder()
                .product(product).size("M").stock(3).build();
        variant.setId(200L);
        product.getVariants().add(variant);
        stubCheckoutBasics();

        assertThatThrownBy(() -> orderService.checkout(1L, codRequest()))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("size/color options");

        verify(productRepository, never()).decrementStock(anyLong(), anyInt());
    }

    @Test
    void checkout_rejectsLine_whenVariantWasRetired() {
        ProductVariant variant = addVariantToProductAndCart(0);
        variant.setActive(false);
        stubCheckoutBasics();

        assertThatThrownBy(() -> orderService.checkout(1L, codRequest()))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("no longer available");
    }

    // ---- cancel / return: stock restore ------------------------------------------------

    private Order orderWithLine(OrderStatus status, ProductVariant variant) {
        Order order = Order.builder().user(user).status(status).totalAmount(BigDecimal.valueOf(2000)).build();
        order.setId(900L);
        OrderItem line = OrderItem.builder()
                .order(order).product(product).variant(variant)
                .variantLabel(variant != null ? variant.getLabel() : null)
                .quantity(2).priceAtPurchase(BigDecimal.valueOf(1000)).build();
        order.getItems().add(line);
        order.setPayment(Payment.builder().order(order).method("COD").status(PaymentStatus.PENDING)
                .amount(BigDecimal.valueOf(2000)).build());
        return order;
    }

    private void stubOrderLookup(Order order) {
        when(orderRepository.findByIdForUpdate(order.getId())).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));
        when(orderMapper.toResponse(any(Order.class))).thenReturn(OrderResponse.builder().id(order.getId()).build());
    }

    @Test
    void cancelMyOrder_restoresProductStock_forPlainProduct() {
        Order order = orderWithLine(OrderStatus.CONFIRMED, null);
        stubOrderLookup(order);

        orderService.cancelMyOrder(900L, 1L);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        verify(productRepository).incrementStock(100L, 2);
        verify(productVariantRepository, never()).incrementStock(anyLong(), anyInt());
    }

    @Test
    void cancelMyOrder_recordsCancelledInStatusHistory() {
        Order order = orderWithLine(OrderStatus.PENDING, null);
        stubOrderLookup(order);

        orderService.cancelMyOrder(900L, 1L);

        ArgumentCaptor<OrderStatusHistory> history = ArgumentCaptor.forClass(OrderStatusHistory.class);
        verify(orderStatusHistoryRepository).save(history.capture());
        assertThat(history.getValue().getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(history.getValue().getOrder()).isSameAs(order);
    }

    @Test
    void getOrderById_includesDatedStatusHistory() {
        Order order = orderWithLine(OrderStatus.SHIPPED, null);
        when(orderRepository.findByIdAndUser_Id(900L, 1L)).thenReturn(Optional.of(order));
        when(orderMapper.toResponse(any(Order.class))).thenReturn(OrderResponse.builder().id(900L).build());

        OrderStatusHistory placed = OrderStatusHistory.builder().order(order).status(OrderStatus.PENDING).build();
        placed.setCreatedAt(java.time.LocalDateTime.of(2026, 10, 1, 9, 0));
        OrderStatusHistory shipped = OrderStatusHistory.builder().order(order).status(OrderStatus.SHIPPED).build();
        shipped.setCreatedAt(java.time.LocalDateTime.of(2026, 10, 3, 14, 30));
        when(orderStatusHistoryRepository.findByOrder_IdOrderByCreatedAtAscIdAsc(900L))
                .thenReturn(List.of(placed, shipped));

        OrderResponse response = orderService.getOrderById(900L, 1L, false);

        assertThat(response.getStatusHistory()).hasSize(2);
        assertThat(response.getStatusHistory().get(0).getStatus()).isEqualTo(OrderStatus.PENDING);
        assertThat(response.getStatusHistory().get(1).getChangedAt())
                .isEqualTo(java.time.LocalDateTime.of(2026, 10, 3, 14, 30));
    }

    @Test
    void cancelMyOrder_restoresVariantAndProductStock_forVariantLine() {
        ProductVariant variant = ProductVariant.builder().product(product).size("M").stock(0).build();
        variant.setId(200L);
        product.getVariants().add(variant);
        Order order = orderWithLine(OrderStatus.PENDING, variant);
        stubOrderLookup(order);
        when(productVariantRepository.incrementStock(200L, 2)).thenReturn(1);

        orderService.cancelMyOrder(900L, 1L);

        verify(productVariantRepository).incrementStock(200L, 2);
        verify(productRepository).incrementStock(100L, 2);
    }

    @Test
    void cancelMyOrder_doesNotRestockRetiredVariant() {
        ProductVariant variant = ProductVariant.builder().product(product).size("M").stock(0).active(false).build();
        variant.setId(200L);
        Order order = orderWithLine(OrderStatus.PENDING, variant);
        stubOrderLookup(order);
        when(productVariantRepository.incrementStock(200L, 2)).thenReturn(0); // query skips inactive rows

        orderService.cancelMyOrder(900L, 1L);

        verify(productRepository, never()).incrementStock(anyLong(), anyInt());
    }

    @Test
    void cancelMyOrder_doesNotRestockPlainLine_whenProductNowHasVariants() {
        ProductVariant variant = ProductVariant.builder().product(product).size("M").stock(3).build();
        variant.setId(200L);
        product.getVariants().add(variant);
        Order order = orderWithLine(OrderStatus.PENDING, null);
        stubOrderLookup(order);

        orderService.cancelMyOrder(900L, 1L);

        verify(productRepository, never()).incrementStock(anyLong(), anyInt());
    }

    @Test
    void cancelMyOrder_releasesCoupon_andMarksPaidOrderRefunded() {
        Order order = orderWithLine(OrderStatus.CONFIRMED, null);
        order.setCoupon(Coupon.builder().build());
        order.getPayment().setStatus(PaymentStatus.SUCCESS);
        stubOrderLookup(order);

        orderService.cancelMyOrder(900L, 1L);

        verify(couponRedemptionRepository).deleteByOrderId(900L);
        assertThat(order.getPayment().getStatus()).isEqualTo(PaymentStatus.REFUNDED);
    }

    @Test
    void cancelMyOrder_rejectsShippedOrder_withoutTouchingStock() {
        Order order = orderWithLine(OrderStatus.SHIPPED, null);
        when(orderRepository.findByIdForUpdate(900L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.cancelMyOrder(900L, 1L))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("already shipped");

        verify(productRepository, never()).incrementStock(anyLong(), anyInt());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void cancelMyOrder_hidesOrdersOfOtherUsers() {
        Order order = orderWithLine(OrderStatus.PENDING, null);
        when(orderRepository.findByIdForUpdate(900L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.cancelMyOrder(900L, 999L))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(productRepository, never()).incrementStock(anyLong(), anyInt());
    }

    @Test
    void updateOrderStatus_restocks_whenAdminCancels_andWhenOrderIsReturned() {
        Order cancelled = orderWithLine(OrderStatus.PENDING, null);
        stubOrderLookup(cancelled);
        when(orderRepository.findById(900L)).thenReturn(Optional.of(cancelled));

        OrderStatusUpdateRequest cancel = new OrderStatusUpdateRequest();
        cancel.setStatus(OrderStatus.CANCELLED);
        orderService.updateOrderStatus(900L, cancel, 77L, true);
        verify(productRepository, times(1)).incrementStock(100L, 2);

        Order delivered = orderWithLine(OrderStatus.DELIVERED, null);
        delivered.setId(901L);
        when(orderRepository.findByIdForUpdate(901L)).thenReturn(Optional.of(delivered));
        when(orderRepository.findById(901L)).thenReturn(Optional.of(delivered));
        when(orderMapper.toResponse(any(Order.class))).thenReturn(OrderResponse.builder().id(901L).build());

        OrderStatusUpdateRequest returned = new OrderStatusUpdateRequest();
        returned.setStatus(OrderStatus.RETURNED);
        orderService.updateOrderStatus(901L, returned, 77L, true);
        verify(productRepository, times(2)).incrementStock(100L, 2);
    }

    @Test
    void updateOrderStatus_doesNotRestock_onShipOrConfirm() {
        Order order = orderWithLine(OrderStatus.PENDING, null);
        stubOrderLookup(order);
        when(orderRepository.findById(900L)).thenReturn(Optional.of(order));

        OrderStatusUpdateRequest confirm = new OrderStatusUpdateRequest();
        confirm.setStatus(OrderStatus.CONFIRMED);
        orderService.updateOrderStatus(900L, confirm, 77L, true);

        verify(productRepository, never()).incrementStock(anyLong(), anyInt());
    }
}
