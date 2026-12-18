// src/main/java/com/ecommerce/ecommerce_backend/repository/NewsletterSubscriberRepository.java
package com.ecommerce.ecommerce_backend.repository;

import com.ecommerce.ecommerce_backend.entity.NewsletterSubscriber;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NewsletterSubscriberRepository extends JpaRepository<NewsletterSubscriber, Long> {
    boolean existsByEmail(String email);
}
