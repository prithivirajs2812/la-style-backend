package com.ecommerce.ecommerce_backend.service;

import com.ecommerce.ecommerce_backend.Enum.OrderStatus;
import com.ecommerce.ecommerce_backend.Enum.PaymentStatus;
import com.ecommerce.ecommerce_backend.dto.order.*;
import com.ecommerce.ecommerce_backend.entity.*;
import com.ecommerce.ecommerce_backend.exception.BadRequestException;
import com.ecommerce.ecommerce_backend.entity.Seller;
import com.ecommerce.ecommerce_backend.exception.ForbiddenException;
import com.ecommerce.ecommerce_backend.exception.ResourceNotFoundException;
import com.ecommerce.ecommerce_backend.mapper.OrderMapper;
import com.ecommerce.ecommerce_backend.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class OrderService
{

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final AddressRepository addressRepository;
    private final UserRepository userRepository;
    private final OrderMapper orderMapper;
    private final CouponService couponService;
    private final CouponRedemptionRepository couponRedemptionRepository;
    private final SellerRepository sellerRepository;
    private final OrderItemRepository orderItemRepository;
    private final NotificationService notificationService;
    private final ProductVariantRepository productVariantRepository;
    private final OrderStatusHistoryRepository orderStatusHistoryRepository;

    @Transactional
    public OrderResponse checkout(Long userId, CheckoutRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Cart cart = cartRepository.findByUser_Id(userId)
                .orElseThrow(() -> new BadRequestException("Your cart is empty"));

        List<CartItem> cartItems = cartItemRepository.findByCart_Id(cart.getId());
        if (cartItems.isEmpty()) {
            throw new BadRequestException("Your cart is empty");
        }

        Address address = addressRepository.findById(request.getAddressId())
                .filter(a -> a.getUser().getId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Shipping address not found"));

        Coupon coupon = null;
        if (request.getCouponCode() != null && !request.getCouponCode().isBlank()) {
            coupon = couponService.validateForCheckout(request.getCouponCode(), userId);
        }

        // Snapshot everything we need from each cart line BEFORE the bulk stock
        // update runs — clearAutomatically detaches these Product proxies once
        // decrementStock executes, so we must never touch them again afterward
        // (plain ids and strings are captured up front for exactly that reason).
        record LineSnapshot(Long productId, Product product, Long variantId, ProductVariant variant,
                            String variantLabel, Integer quantity, BigDecimal price, String displayName) {}

        List<LineSnapshot> snapshots = new ArrayList<>();
        for (CartItem item : cartItems) {
            Product product = item.getProduct();
            ProductVariant variant = item.getVariant();

            String label = variant != null ? variant.getLabel() : null;
            String displayName = label != null ? product.getTitle() + " (" + label + ")" : product.getTitle();

            // A variant product must be bought through one of its active options. Lines that
            // predate the product getting variants, or whose option was retired, can't be ordered.
            if (variant == null && product.hasActiveVariants()) {
                throw new BadRequestException(
                        "\"" + product.getTitle() + "\" now has size/color options. Please re-add it from the product page."
                );
            }
            if (variant != null && !variant.isActive()) {
                throw new BadRequestException(
                        "\"" + displayName + "\" is no longer available. Please remove it from your cart."
                );
            }

            snapshots.add(new LineSnapshot(
                    product.getId(), product,
                    variant != null ? variant.getId() : null, variant,
                    label, item.getQuantity(), product.getEffectivePrice(), displayName));
        }

        // Now it's safe to run the atomic decrements — even though they clear the
        // persistence context, we no longer need to read anything further from
        // the entities themselves. Variant lines decrement both the variant's own stock
        // and the product-level total (which mirrors the sum of its variants).
        for (LineSnapshot snap : snapshots) {
            if (snap.variantId() != null) {
                int variantUpdated = productVariantRepository.decrementStock(snap.variantId(), snap.quantity());
                if (variantUpdated == 0) {
                    throw new BadRequestException(
                            "\"" + snap.displayName() + "\" no longer has enough stock. Please update your cart."
                    );
                }
            }

            int updated = productRepository.decrementStock(snap.productId(), snap.quantity());
            if (updated == 0) {
                throw new BadRequestException(
                        "\"" + snap.displayName() + "\" no longer has enough stock. Please update your cart."
                );
            }
        }

        Order order = Order.builder()
                .user(user)
                .status(OrderStatus.PENDING)
                .coupon(coupon)
                .totalAmount(BigDecimal.ZERO)
                .build();

        BigDecimal total = BigDecimal.ZERO;
        for (LineSnapshot snap : snapshots) {
            BigDecimal lineTotal = snap.price().multiply(BigDecimal.valueOf(snap.quantity()));
            total = total.add(lineTotal);

            OrderItem orderItem = OrderItem.builder()
                    .order(order)
                    .product(snap.product())
                    .variant(snap.variant())
                    .variantLabel(snap.variantLabel())
                    .quantity(snap.quantity())
                    .priceAtPurchase(snap.price())
                    .build();
            order.getItems().add(orderItem);
        }

        if (coupon != null) {
            BigDecimal discount = total.multiply(coupon.getDiscountPercent()).divide(BigDecimal.valueOf(100));
            total = total.subtract(discount);
        }
        BigDecimal finalTotal = total.setScale(2, RoundingMode.HALF_UP);
        order.setTotalAmount(finalTotal);

        Order savedOrder = orderRepository.save(order);
        recordStatus(savedOrder, OrderStatus.PENDING);

        // OrderService.java — inside checkout(), replace the Payment builder block
        Payment payment = Payment.builder()
                .order(savedOrder)
                .method(request.getPaymentMethod())
                .status("COD".equalsIgnoreCase(request.getPaymentMethod()) ? PaymentStatus.PENDING : PaymentStatus.SUCCESS)
                .amount(finalTotal)
                .build();
        savedOrder.setPayment(payment);
        orderRepository.save(savedOrder);

        if (coupon != null) {
            try {
                CouponRedemption redemption = CouponRedemption.builder()
                        .coupon(coupon)
                        .user(user)
                        .order(savedOrder)
                        .build();
                couponRedemptionRepository.saveAndFlush(redemption);
            } catch (DataIntegrityViolationException ex) {
                throw new BadRequestException("This coupon has already been used");
            }
        }

        cartItemRepository.deleteAllByCart_Id(cart.getId());

        notificationService.create(
                user,
                "Your order #" + savedOrder.getId() + " has been placed successfully.",
                "ORDER_PLACED"
        );


        return buildDetailedOrderResponse(savedOrder);
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> getMyOrders(Long userId, Pageable pageable) {
        return orderRepository.findByUser_Id(userId, pageable).map(this::buildOrderResponse);
    }

    // OrderService.java — replace getOrderById with this
    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long orderId, Long userId, boolean isAdmin) {
        Order order = resolveAccessibleOrder(orderId, userId, isAdmin);
        return buildDetailedOrderResponse(order);
    }

    private Order resolveAccessibleOrder(Long orderId, Long userId, boolean isAdmin) {
        if (isAdmin) {
            return findOrderOrThrow(orderId);
        }

        return orderRepository.findByIdAndUser_Id(orderId, userId)
                .orElseGet(() -> {
                    Long sellerId = sellerRepository.findByUser_Id(userId).map(Seller::getId).orElse(null);
                    if (sellerId != null && orderItemRepository.existsByOrder_IdAndProduct_Seller_Id(orderId, sellerId)) {
                        return findOrderOrThrow(orderId);
                    }
                    throw new ResourceNotFoundException("Order not found");
                });
    }

    @Transactional
    public OrderResponse updateOrderStatus(Long orderId, OrderStatusUpdateRequest request, Long userId, boolean isAdmin) {
        lockOrderOrThrow(orderId);
        Order order = resolveAccessibleOrder(orderId, userId, isAdmin);

        return buildDetailedOrderResponse(transitionOrder(order, request.getStatus()));
    }

    /**
     * Lets a customer cancel their own order, but only before it ships. The order is locked
     * first, so a seller shipping it at the same moment can't race with the cancellation.
     */
    @Transactional
    public OrderResponse cancelMyOrder(Long orderId, Long userId) {
        Order order = lockOrderOrThrow(orderId);

        // Same 404 for "doesn't exist" and "belongs to someone else" — don't leak order ids.
        if (!order.getUser().getId().equals(userId)) {
            throw new ResourceNotFoundException("Order not found");
        }

        if (order.getStatus() != OrderStatus.PENDING && order.getStatus() != OrderStatus.CONFIRMED) {
            throw new BadRequestException(
                    "Order #" + order.getId() + " can't be cancelled because it is already "
                            + order.getStatus().name().toLowerCase() + "."
            );
        }

        Order saved = transitionOrder(order, OrderStatus.CANCELLED);
        notifySellersOfCancellation(saved);
        return buildDetailedOrderResponse(saved);
    }

    private Order lockOrderOrThrow(Long orderId) {
        return orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
    }

    /** The single place where an order changes status, so every path has the same side effects. */
    private Order transitionOrder(Order order, OrderStatus next) {
        validateStatusTransition(order.getStatus(), next);

        order.setStatus(next);
        applyPaymentSideEffects(order, next);

        if (next == OrderStatus.CANCELLED || next == OrderStatus.RETURNED) {
            restockItems(order);
        }
        if (next == OrderStatus.CANCELLED && order.getCoupon() != null) {
            // Coupons are one-per-user; cancelling shouldn't burn the customer's only use.
            couponRedemptionRepository.deleteByOrderId(order.getId());
        }

        Order saved = orderRepository.save(order);
        recordStatus(saved, next);

        notificationService.create(
                saved.getUser(),
                buildStatusChangeMessage(saved),
                "ORDER_STATUS"
        );
        return saved;
    }

    /**
     * Returns the units of a cancelled/returned order to inventory.
     *
     *  - variant line, variant still active -> variant stock + product total (which mirrors the sum)
     *  - variant line, variant retired      -> nothing, a retired variant must stay at 0
     *  - plain line, product has no options -> product stock
     *  - plain line, product gained options -> nothing, adding to the total would break the
     *                                          "total = sum of variants" rule
     */
    private void restockItems(Order order) {
        for (OrderItem item : order.getItems()) {
            Product product = item.getProduct();
            ProductVariant variant = item.getVariant();
            int quantity = item.getQuantity();

            if (variant != null) {
                if (productVariantRepository.incrementStock(variant.getId(), quantity) > 0) {
                    productRepository.incrementStock(product.getId(), quantity);
                }
            } else if (!product.hasActiveVariants()) {
                productRepository.incrementStock(product.getId(), quantity);
            }
        }
    }

    private void notifySellersOfCancellation(Order order) {
        Map<Long, User> sellerUsers = new LinkedHashMap<>();
        for (OrderItem item : order.getItems()) {
            Seller seller = item.getProduct().getSeller();
            if (seller != null && seller.getUser() != null) {
                sellerUsers.putIfAbsent(seller.getId(), seller.getUser());
            }
        }
        sellerUsers.values().forEach(sellerUser -> notificationService.create(
                sellerUser,
                "Order #" + order.getId() + " was cancelled by the customer.",
                "ORDER_STATUS"
        ));
    }

    private String buildStatusChangeMessage(Order order) {
        return switch (order.getStatus()) {
            case CONFIRMED -> "Your order #" + order.getId() + " has been confirmed.";
            case SHIPPED -> "Your order #" + order.getId() + " has shipped.";
            case DELIVERED -> "Your order #" + order.getId() + " has been delivered.";
            case CANCELLED -> "Your order #" + order.getId() + " was cancelled.";
            case RETURNED -> "Your order #" + order.getId() + " return has been processed.";
            case PENDING -> "Your order #" + order.getId() + " is pending.";
        };
    }

    private void applyPaymentSideEffects(Order order, OrderStatus newStatus) {
        Payment payment = order.getPayment();
        if (payment == null) return;

        if (newStatus == OrderStatus.DELIVERED && payment.getStatus() == PaymentStatus.PENDING) {
            // COD payments settle on delivery.
            payment.setStatus(PaymentStatus.SUCCESS);
        } else if (newStatus == OrderStatus.CANCELLED && payment.getStatus() == PaymentStatus.SUCCESS) {
            // Already-paid order cancelled — mark for refund rather than leaving it
            // looking like a completed, uncontested sale.
            payment.setStatus(PaymentStatus.REFUNDED);
        } else if (newStatus == OrderStatus.RETURNED && payment.getStatus() == PaymentStatus.SUCCESS) {
            // Product returned after delivery — refund the full payment.
            payment.setStatus(PaymentStatus.REFUNDED);
        }
    }

    private void validateStatusTransition(OrderStatus current, OrderStatus next) {
        boolean valid = switch (current) {
            case PENDING -> next == OrderStatus.CONFIRMED || next == OrderStatus.CANCELLED;
            case CONFIRMED -> next == OrderStatus.SHIPPED || next == OrderStatus.CANCELLED;
            case SHIPPED -> next == OrderStatus.DELIVERED;
            case DELIVERED -> next == OrderStatus.RETURNED;
            case CANCELLED, RETURNED -> false;
        };

        if (!valid) {
            throw new BadRequestException(
                    "Cannot transition order from " + current + " to " + next
            );
        }
    }

    private Order findOrderOrThrow(Long orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + orderId));
    }

    @Transactional(readOnly = true)
    public Page<SellerOrderResponse> getSellerOrders(Long userId, Pageable pageable) {
        Seller seller = sellerRepository.findByUser_Id(userId)
                .orElseThrow(() -> new ForbiddenException("Only registered sellers can view their orders"));

        return orderRepository.findOrdersContainingSellerProducts(seller.getId(), pageable)
                .map(order -> buildSellerOrderResponse(order, seller.getId()));
    }

    private SellerOrderResponse buildSellerOrderResponse(Order order, Long sellerId) {
        List<OrderItemResponse> sellerItems = order.getItems().stream()
                .filter(item -> item.getProduct().getSeller().getId().equals(sellerId))
                .map(item -> {
                    OrderItemResponse response = orderMapper.toItemResponse(item);
                    response.setLineTotal(item.getPriceAtPurchase().multiply(BigDecimal.valueOf(item.getQuantity())));
                    return response;
                })
                .toList();

        BigDecimal sellerSubtotal = sellerItems.stream()
                .map(OrderItemResponse::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return SellerOrderResponse.builder()
                .id(order.getId())
                .status(order.getStatus())
                .items(sellerItems)
                .sellerSubtotal(sellerSubtotal)
                .orderTotalAmount(order.getTotalAmount())
                .createdAt(order.getCreatedAt())
                .build();
    }

    private void recordStatus(Order order, OrderStatus status) {
        orderStatusHistoryRepository.save(OrderStatusHistory.builder().order(order).status(status).build());
    }

    /** Order response plus the dated status history (single-order views only; lists skip it). */
    private OrderResponse buildDetailedOrderResponse(Order order) {
        OrderResponse response = buildOrderResponse(order);
        List<OrderStatusHistoryResponse> history = orderStatusHistoryRepository
                .findByOrder_IdOrderByCreatedAtAscIdAsc(order.getId()).stream()
                .map(h -> OrderStatusHistoryResponse.builder().status(h.getStatus()).changedAt(h.getCreatedAt()).build())
                .toList();
        response.setStatusHistory(history);
        return response;
    }

    private OrderResponse buildOrderResponse(Order order) {
        OrderResponse response = orderMapper.toResponse(order);
        List<OrderItemResponse> items = response.getItems();
        if (items != null) {
            items.forEach(item ->
                    item.setLineTotal(item.getPriceAtPurchase().multiply(BigDecimal.valueOf(item.getQuantity())))
            );
        }
        return response;
    }
}