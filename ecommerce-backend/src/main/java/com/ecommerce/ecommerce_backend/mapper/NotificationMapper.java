// src/main/java/com/ecommerce/ecommerce_backend/mapper/NotificationMapper.java
package com.ecommerce.ecommerce_backend.mapper;

import com.ecommerce.ecommerce_backend.dto.notification.NotificationResponse;
import com.ecommerce.ecommerce_backend.entity.Notification;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface NotificationMapper {

    NotificationResponse toResponse(Notification notification);
}