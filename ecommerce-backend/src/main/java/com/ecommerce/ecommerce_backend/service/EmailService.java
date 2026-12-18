// EmailService.java
package com.ecommerce.ecommerce_backend.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${app.mail.admin-notification-address}")
    private String adminNotificationAddress;

    @Value("${app.mail.from-address}")
    private String fromAddress;

    public void notifyAdminOfContactMessage(String senderName, String senderEmail, String message) {
        if (adminNotificationAddress == null || adminNotificationAddress.isBlank()) {
            return;
        }
        if (fromAddress == null || fromAddress.isBlank()) {
            return;
        }

        try {
            SimpleMailMessage mail = new SimpleMailMessage();
            mail.setFrom(fromAddress);
            mail.setTo(adminNotificationAddress);
            mail.setSubject("New contact message from " + senderName);
            mail.setText(
                    "You've received a new contact form submission.\n\n" +
                            "From: " + senderName + " (" + senderEmail + ")\n\n" +
                            "Message:\n" + message
            );
            mailSender.send(mail);
        } catch (Exception ex) {
            System.out.println(ex.getMessage());
        }
    }
}