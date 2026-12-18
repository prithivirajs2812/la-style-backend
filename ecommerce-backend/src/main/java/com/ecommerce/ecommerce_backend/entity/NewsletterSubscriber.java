// src/main/java/com/ecommerce/ecommerce_backend/entity/NewsletterSubscriber.java
package com.ecommerce.ecommerce_backend.entity;

import jakarta.persistence.*;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "newsletter_subscribers", uniqueConstraints = @UniqueConstraint(columnNames = "email"))
public class NewsletterSubscriber extends BaseEntity {

    /** Stored lower-cased and trimmed so the same address cannot be added twice. */
    @Column(nullable = false, length = 254)
    private String email;
}
