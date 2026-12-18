// src/test/java/com/ecommerce/ecommerce_backend/service/NewsletterServiceTest.java
package com.ecommerce.ecommerce_backend.service;

import com.ecommerce.ecommerce_backend.entity.NewsletterSubscriber;
import com.ecommerce.ecommerce_backend.repository.NewsletterSubscriberRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NewsletterServiceTest {

    @Mock
    private NewsletterSubscriberRepository repository;

    @InjectMocks
    private NewsletterService service;

    @Test
    void subscribe_normalisesEmailBeforeSaving() {
        when(repository.existsByEmail("sam@example.com")).thenReturn(false);

        service.subscribe("  Sam@Example.COM ");

        ArgumentCaptor<NewsletterSubscriber> saved = ArgumentCaptor.forClass(NewsletterSubscriber.class);
        verify(repository).save(saved.capture());
        assertEquals("sam@example.com", saved.getValue().getEmail());
    }

    @Test
    void subscribe_existingEmail_isSilentNoOp() {
        when(repository.existsByEmail("sam@example.com")).thenReturn(true);

        service.subscribe("sam@example.com");

        verify(repository, never()).save(any());
    }

    @Test
    void subscribe_raceDuplicate_doesNotThrow() {
        when(repository.existsByEmail("sam@example.com")).thenReturn(false);
        when(repository.save(any())).thenThrow(new DataIntegrityViolationException("dup"));

        service.subscribe("sam@example.com");
    }
}
