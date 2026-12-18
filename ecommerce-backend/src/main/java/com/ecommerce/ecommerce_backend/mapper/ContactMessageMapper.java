// src/main/java/com/ecommerce/ecommerce_backend/mapper/ContactMessageMapper.java
package com.ecommerce.ecommerce_backend.mapper;

import com.ecommerce.ecommerce_backend.dto.contact.ContactMessageRequest;
import com.ecommerce.ecommerce_backend.dto.contact.ContactMessageResponse;
import com.ecommerce.ecommerce_backend.entity.ContactMessage;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ContactMessageMapper {

    ContactMessage toEntity(ContactMessageRequest request);

    ContactMessageResponse toResponse(ContactMessage contactMessage);
}