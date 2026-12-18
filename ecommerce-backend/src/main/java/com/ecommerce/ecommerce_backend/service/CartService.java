package com.ecommerce.ecommerce_backend.service;

import com.ecommerce.ecommerce_backend.dto.cart.*;
import com.ecommerce.ecommerce_backend.entity.Cart;
import com.ecommerce.ecommerce_backend.entity.ProductVariant;
import com.ecommerce.ecommerce_backend.entity.CartItem;
import com.ecommerce.ecommerce_backend.entity.Product;
import com.ecommerce.ecommerce_backend.entity.User;
import com.ecommerce.ecommerce_backend.exception.BadRequestException;
import com.ecommerce.ecommerce_backend.exception.ResourceNotFoundException;
import com.ecommerce.ecommerce_backend.mapper.CartItemMapper;
import com.ecommerce.ecommerce_backend.repository.CartItemRepository;
import com.ecommerce.ecommerce_backend.repository.CartRepository;
import com.ecommerce.ecommerce_backend.repository.ProductRepository;
import com.ecommerce.ecommerce_backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final CartItemMapper cartItemMapper;

    @Transactional
    public CartResponse getCart(Long userId) {
        Cart cart = getOrCreateCart(userId);
        return buildCartResponse(cart);
    }

    @Transactional
    public CartResponse addItem(Long userId, AddCartItemRequest request) {
        Cart cart = getOrCreateCart(userId);

        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + request.getProductId()));

        ProductVariant variant = resolveVariant(product, request.getVariantId());
        int availableStock = variant != null ? variant.getStock() : product.getStock();
        String displayName = displayName(product, variant);

        CartItem existingItem = (variant != null
                ? cartItemRepository.findByCart_IdAndProduct_IdAndVariant_Id(cart.getId(), product.getId(), variant.getId())
                : cartItemRepository.findByCart_IdAndProduct_IdAndVariantIsNull(cart.getId(), product.getId()))
                .orElse(null);

        // If the item was sitting in "saved for later", adding it again should bring
        // it back into the active cart rather than silently growing a saved-away quantity.
        int existingActiveQuantity = (existingItem != null && !existingItem.isSavedForLater())
                ? existingItem.getQuantity()
                : 0;
        int requestedTotalQuantity = request.getQuantity() + existingActiveQuantity;

        if (requestedTotalQuantity > availableStock) {
            throw new BadRequestException(
                    "Only " + availableStock + " unit(s) of \"" + displayName + "\" available in stock"
            );
        }

        if (existingItem != null) {
            existingItem.setQuantity(requestedTotalQuantity);
            existingItem.setSavedForLater(false);
            cartItemRepository.save(existingItem);
        } else {
            CartItem newItem = CartItem.builder()
                    .cart(cart)
                    .product(product)
                    .variant(variant)
                    .quantity(request.getQuantity())
                    .build();
            cartItemRepository.save(newItem);
        }

        return buildCartResponse(cart);
    }

    @Transactional
    public CartResponse updateItemQuantity(Long userId, Long itemId, UpdateCartItemRequest request) {
        CartItem item = cartItemRepository.findByIdAndCart_User_Id(itemId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found"));

        int availableStock = item.availableStock();
        if (request.getQuantity() > availableStock) {
            throw new BadRequestException(
                    "Only " + availableStock + " unit(s) of \"" + displayName(item.getProduct(), item.getVariant()) + "\" available in stock"
            );
        }

        item.setQuantity(request.getQuantity());
        cartItemRepository.save(item);

        return buildCartResponse(item.getCart());
    }

    @Transactional
    public CartResponse removeItem(Long userId, Long itemId) {
        CartItem item = cartItemRepository.findByIdAndCart_User_Id(itemId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found"));

        Cart cart = item.getCart();
        cartItemRepository.delete(item);

        return buildCartResponse(cart);
    }

    @Transactional
    public CartResponse saveForLater(Long userId, Long itemId) {
        CartItem item = cartItemRepository.findByIdAndCart_User_Id(itemId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found"));

        item.setSavedForLater(true);
        cartItemRepository.save(item);

        return buildCartResponse(item.getCart());
    }

    @Transactional
    public CartResponse moveToCart(Long userId, Long itemId) {
        CartItem item = cartItemRepository.findByIdAndCart_User_Id(itemId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found"));

        int availableStock = item.availableStock();
        if (availableStock <= 0) {
            throw new BadRequestException("\"" + displayName(item.getProduct(), item.getVariant()) + "\" is out of stock");
        }

        // Stock may have dropped while this sat saved away — clamp rather than
        // hard-failing the move, so the action always succeeds.
        if (item.getQuantity() > availableStock) {
            item.setQuantity(availableStock);
        }

        item.setSavedForLater(false);
        cartItemRepository.save(item);

        return buildCartResponse(item.getCart());
    }

    @Transactional
    public void clearCart(Long userId) {
        Cart cart = getOrCreateCart(userId);
        // Only the active items — "Clear cart" shouldn't also wipe out what
        // the user deliberately set aside in "Saved for later".
        cartItemRepository.deleteByCart_IdAndSavedForLaterFalse(cart.getId());
    }

    /**
     * Products with size/colour options must be added with a specific active variant;
     * products without options must not carry one.
     */
    private ProductVariant resolveVariant(Product product, Long variantId) {
        if (!product.hasActiveVariants()) {
            if (variantId != null) {
                throw new BadRequestException("This product has no size or color options");
            }
            return null;
        }
        if (variantId == null) {
            throw new BadRequestException("Please select a size or color option");
        }
        return product.getVariants().stream()
                .filter(v -> v.isActive() && v.getId().equals(variantId))
                .findFirst()
                .orElseThrow(() -> new BadRequestException("The selected option is not available for this product"));
    }

    private String displayName(Product product, ProductVariant variant) {
        return variant == null ? product.getTitle() : product.getTitle() + " (" + variant.getLabel() + ")";
    }

    private Cart getOrCreateCart(Long userId) {
        return cartRepository.findByUser_Id(userId)
                .orElseGet(() -> {
                    User user = userRepository.findById(userId)
                            .orElseThrow(() -> new ResourceNotFoundException("User not found"));
                    Cart newCart = Cart.builder().user(user).build();
                    return cartRepository.save(newCart);
                });
    }

    private CartResponse buildCartResponse(Cart cart) {
        List<CartItem> allItems = cartItemRepository.findByCart_Id(cart.getId());

        List<CartItem> activeItems = allItems.stream().filter(i -> !i.isSavedForLater()).toList();
        List<CartItem> savedItems = allItems.stream().filter(CartItem::isSavedForLater).toList();

        List<CartItemResponse> itemResponses = activeItems.stream()
                .map(this::toResponseWithSubtotal)
                .toList();

        List<CartItemResponse> savedItemResponses = savedItems.stream()
                .map(this::toResponseWithSubtotal)
                .toList();

        BigDecimal totalAmount = itemResponses.stream()
                .map(CartItemResponse::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        int totalItems = itemResponses.stream()
                .mapToInt(CartItemResponse::getQuantity)
                .sum();

        return CartResponse.builder()
                .id(cart.getId())
                .items(itemResponses)
                .savedItems(savedItemResponses)
                .totalItems(totalItems)
                .totalAmount(totalAmount)
                .build();
    }

    private CartItemResponse toResponseWithSubtotal(CartItem item) {
        CartItemResponse response = cartItemMapper.toResponse(item);
        BigDecimal subtotal = item.getProduct().getEffectivePrice().multiply(BigDecimal.valueOf(item.getQuantity()));
        response.setSubtotal(subtotal);
        return response;
    }
}