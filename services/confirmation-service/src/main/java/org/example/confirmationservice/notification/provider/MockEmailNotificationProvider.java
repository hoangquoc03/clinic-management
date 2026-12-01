package org.example.confirmationservice.notification.provider;

import org.example.confirmationservice.domain.enums.DeliveryStatus;
import org.example.confirmationservice.domain.enums.NotificationChannel;
import org.springframework.stereotype.Component;

@Component
public class MockEmailNotificationProvider implements NotificationProvider {
    @Override
    public NotificationChannel channel() {
        return NotificationChannel.EMAIL;
    }

    @Override
    public NotificationResult send(String recipient, String confirmationCode, String confirmationToken) {
        return new NotificationResult(DeliveryStatus.SENT, null);
    }
}
