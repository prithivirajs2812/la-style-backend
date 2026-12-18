// src/main/java/com/ecommerce/ecommerce_backend/controller/NewsletterController.java
package com.ecommerce.ecommerce_backend.controller;

import com.ecommerce.ecommerce_backend.dto.newsletter.NewsletterSubscribeRequest;
import com.ecommerce.ecommerce_backend.service.NewsletterService;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/newsletter")
@RequiredArgsConstructor
public class NewsletterController {

    private final NewsletterService newsletterService;

    @PostMapping
    @SecurityRequirements
    public ResponseEntity<Void> subscribe(@Valid @RequestBody NewsletterSubscribeRequest request) {
        newsletterService.subscribe(request.getEmail());
        return ResponseEntity.noContent().build();
    }
}
