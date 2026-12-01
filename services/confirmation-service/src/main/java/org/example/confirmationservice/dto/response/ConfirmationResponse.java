package org.example.confirmationservice.dto.response;

import org.example.confirmationservice.domain.enums.ConfirmationStatus;
import org.example.confirmationservice.domain.enums.DeliveryStatus;
import org.example.confirmationservice.domain.enums.NotificationChannel;

import java.time.LocalDateTime;

public record ConfirmationResponse(
        Long id,
        String confirmationCode,
        Long appointmentId,
        Long patientId,
        String patientName,
        NotificationChannel channel,
        ConfirmationStatus status,
        DeliveryStatus deliveryStatus,
        LocalDateTime expiresAt,
        LocalDateTime sentAt,
        LocalDateTime createdAt) {
}
