package org.example.confirmationservice.notification.provider;

import org.example.confirmationservice.domain.enums.NotificationChannel;

public interface NotificationProvider {
    NotificationChannel channel();
    NotificationResult send(String recipient, String confirmationCode, String confirmationToken);
}
