// src/main/java/com/ecommerce/ecommerce_backend/controller/SellerController.java
package com.ecommerce.ecommerce_backend.controller;

import com.ecommerce.ecommerce_backend.dto.seller.SellerRegistrationRequest;
import com.ecommerce.ecommerce_backend.dto.seller.SellerResponse;
import com.ecommerce.ecommerce_backend.security.UserPrincipal;
import com.ecommerce.ecommerce_backend.service.SellerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/sellers")
@RequiredArgsConstructor
public class SellerController {

    private final SellerService sellerService;

    @PostMapping("/register")
    public ResponseEntity<SellerResponse> registerAsSeller(
            @Valid @RequestBody SellerRegistrationRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        SellerResponse response = sellerService.registerAsSeller(principal.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/me")
    public ResponseEntity<SellerResponse> getMySellerProfile(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(sellerService.getMySellerProfile(principal.getId()));
    }
}