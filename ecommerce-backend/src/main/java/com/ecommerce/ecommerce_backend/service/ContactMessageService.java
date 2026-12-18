// ContactMessageService.java — add EmailService to the constructor and call it
package com.ecommerce.ecommerce_backend.service;

import com.ecommerce.ecommerce_backend.dto.contact.ContactMessageRequest;
import com.ecommerce.ecommerce_backend.dto.contact.ContactMessageResponse;
import com.ecommerce.ecommerce_backend.entity.ContactMessage;
import com.ecommerce.ecommerce_backend.exception.ResourceNotFoundException;
import com.ecommerce.ecommerce_backend.mapper.ContactMessageMapper;
import com.ecommerce.ecommerce_backend.repository.ContactMessageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ContactMessageService {

    private final ContactMessageRepository contactMessageRepository;
    private final ContactMessageMapper contactMessageMapper;
    private final EmailService emailService;

    @Transactional
    public ContactMessageResponse submitMessage(ContactMessageRequest request) {
        ContactMessage message = contactMessageMapper.toEntity(request);
        ContactMessage saved = contactMessageRepository.save(message);

        emailService.notifyAdminOfContactMessage(
                request.getName(), request.getEmail(), request.getMessage()
        );

        return contactMessageMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public Page<ContactMessageResponse> getAllMessages(Pageable pageable) {
        return contactMessageRepository.findAllByOrderByCreatedAtDesc(pageable)
                .map(contactMessageMapper::toResponse);
    }

    @Transactional
    public ContactMessageResponse markAsRead(Long id) {
        ContactMessage message = contactMessageRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Message not found with id: " + id));
        message.setRead(true);
        ContactMessage saved = contactMessageRepository.save(message);
        return contactMessageMapper.toResponse(saved);
    }
}