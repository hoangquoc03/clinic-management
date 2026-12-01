package org.example.confirmationservice.notification.service;

import org.example.confirmationservice.domain.enums.NotificationChannel;
import org.example.confirmationservice.notification.provider.NotificationProvider;
import org.example.confirmationservice.notification.provider.NotificationResult;
import org.springframework.stereotype.Service;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
public class NotificationService {
    private final Map<NotificationChannel, NotificationProvider> providers =
            new EnumMap<>(NotificationChannel.class);

    public NotificationService(List<NotificationProvider> providerList) {
        for (NotificationProvider provider : providerList) {
            providers.put(provider.channel(), provider);
        }
    }

    public NotificationResult send(NotificationChannel channel, String recipient,
                                   String confirmationCode, String confirmationToken) {
        NotificationProvider provider = providers.get(channel);
        if (provider == null) {
            return new NotificationResult(
                    org.example.confirmationservice.domain.enums.DeliveryStatus.FAILED,
                    "No notification provider configured");
        }
        return provider.send(recipient, confirmationCode, confirmationToken);
    }
}
