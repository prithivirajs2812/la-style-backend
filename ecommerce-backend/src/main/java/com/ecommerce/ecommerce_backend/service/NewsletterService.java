// src/main/java/com/ecommerce/ecommerce_backend/service/NewsletterService.java
package com.ecommerce.ecommerce_backend.service;

import com.ecommerce.ecommerce_backend.entity.NewsletterSubscriber;
import com.ecommerce.ecommerce_backend.repository.NewsletterSubscriberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class NewsletterService {

    private final NewsletterSubscriberRepository repository;

    /**
     * Idempotent: subscribing an address that is already on the list succeeds silently,
     * so the public endpoint cannot be used to find out who is subscribed.
     */
    public void subscribe(String rawEmail) {
        String email = rawEmail.trim().toLowerCase(Locale.ROOT);
        if (repository.existsByEmail(email)) {
            return;
        }
        try {
            repository.save(NewsletterSubscriber.builder().email(email).build());
        } catch (DataIntegrityViolationException raceDuplicate) {
            // two requests for the same address at once; the unique constraint already protects us
        }
    }
}
