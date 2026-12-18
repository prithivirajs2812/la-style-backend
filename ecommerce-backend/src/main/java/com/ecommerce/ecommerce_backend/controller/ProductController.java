package com.ecommerce.ecommerce_backend.controller;

import com.ecommerce.ecommerce_backend.dto.product.PriceRangeResponse;
import com.ecommerce.ecommerce_backend.dto.product.ProductCreateRequest;
import com.ecommerce.ecommerce_backend.dto.product.ProductFilterRequest;
import com.ecommerce.ecommerce_backend.dto.product.ProductResponse;
import com.ecommerce.ecommerce_backend.dto.product.ProductSuggestionResponse;
import com.ecommerce.ecommerce_backend.dto.product.ProductUpdateRequest;
import com.ecommerce.ecommerce_backend.security.UserPrincipal;
import com.ecommerce.ecommerce_backend.service.ProductService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Products", description = "Browse, search, and manage product listings")
@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @GetMapping("/{id}")
    public ResponseEntity<ProductResponse> getProduct(@PathVariable Long id) {
        return ResponseEntity.ok(productService.getProductById(id));
    }

    @GetMapping
    public ResponseEntity<Page<ProductResponse>> getAllProducts(
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {
        return ResponseEntity.ok(productService.getAllProducts(pageable));
    }

    @GetMapping("/category/{categoryId}")
    public ResponseEntity<Page<ProductResponse>> getProductsByCategory(
            @PathVariable Long categoryId,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(productService.getProductsByCategory(categoryId, pageable));
    }

    @GetMapping("/search")
    public ResponseEntity<Page<ProductResponse>> searchProducts(
            @RequestParam String keyword,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(productService.searchProducts(keyword, pageable));
    }

    // Unified browse endpoint used by the Shop and Search pages. Every parameter is optional:
    //   q, categoryId, minPrice, maxPrice, minRating, inStock, onSale, sortBy, page, size
    @GetMapping("/filter")
    public ResponseEntity<Page<ProductResponse>> filterProducts(ProductFilterRequest filter) {
        return ResponseEntity.ok(productService.filterProducts(filter));
    }

    @GetMapping("/suggest")
    public ResponseEntity<java.util.List<ProductSuggestionResponse>> suggest(
            @RequestParam String q,
            @RequestParam(defaultValue = "6") int limit) {
        return ResponseEntity.ok(productService.suggest(q, limit));
    }

    @GetMapping("/price-range")
    public ResponseEntity<PriceRangeResponse> getPriceRange() {
        return ResponseEntity.ok(productService.getPriceRange());
    }

    @PostMapping
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<ProductResponse> createProduct(
            @Valid @RequestBody ProductCreateRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        ProductResponse response = productService.createProduct(request, principal.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('SELLER') and @productSecurity.isOwner(#id, authentication.principal.id))")
    public ResponseEntity<ProductResponse> updateProduct(
            @PathVariable Long id,
            @Valid @RequestBody ProductUpdateRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        boolean isAdmin = principal.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        ProductResponse response = productService.updateProduct(id, request, principal.getId(), isAdmin);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('SELLER') and @productSecurity.isOwner(#id, authentication.principal.id))")
    public ResponseEntity<Void> deleteProduct(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        boolean isAdmin = principal.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        productService.deleteProduct(id, principal.getId(), isAdmin);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/mine")
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<Page<ProductResponse>> getMyProducts(
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(productService.getMyProducts(principal.getId(), pageable));
    }

    @GetMapping("/deals")
    public ResponseEntity<Page<ProductResponse>> getDeals(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(productService.getDeals(pageable));
    }

    @GetMapping("/trending")
    public ResponseEntity<java.util.List<ProductResponse>> getTrendingProducts(
            @RequestParam(defaultValue = "8") int limit) {
        return ResponseEntity.ok(productService.getTrendingProducts(limit));
    }
}