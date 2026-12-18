// src/main/java/com/ecommerce/ecommerce_backend/repository/ContactMessageRepository.java
package com.ecommerce.ecommerce_backend.repository;

import com.ecommerce.ecommerce_backend.entity.ContactMessage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ContactMessageRepository extends JpaRepository<ContactMessage, Long> {

    Page<ContactMessage> findAllByOrderByCreatedAtDesc(Pageable pageable);
}