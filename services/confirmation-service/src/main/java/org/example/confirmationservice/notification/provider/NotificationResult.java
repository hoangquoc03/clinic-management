package org.example.confirmationservice.notification.provider;

import org.example.confirmationservice.domain.enums.DeliveryStatus;

public record NotificationResult(DeliveryStatus deliveryStatus, String error) {
}
