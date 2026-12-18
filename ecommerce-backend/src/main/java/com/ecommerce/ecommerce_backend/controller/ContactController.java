// src/main/java/com/ecommerce/ecommerce_backend/controller/ContactController.java
package com.ecommerce.ecommerce_backend.controller;

import com.ecommerce.ecommerce_backend.dto.contact.ContactMessageRequest;
import com.ecommerce.ecommerce_backend.dto.contact.ContactMessageResponse;
import com.ecommerce.ecommerce_backend.service.ContactMessageService;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/contact")
@RequiredArgsConstructor
public class ContactController {

    private final ContactMessageService contactMessageService;

    @PostMapping
    @SecurityRequirements
    public ResponseEntity<ContactMessageResponse> submitMessage(
            @Valid @RequestBody ContactMessageRequest request) {
        ContactMessageResponse response = contactMessageService.submitMessage(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}