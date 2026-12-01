package org.example.confirmationservice.dto.response;

import org.example.confirmationservice.domain.enums.ConfirmationStatus;
import org.example.confirmationservice.domain.enums.DeliveryStatus;
import org.example.confirmationservice.domain.enums.NotificationChannel;

import java.time.LocalDateTime;

public record ConfirmationDetailResponse(
        Long id,
        String confirmationCode,
        Long appointmentId,
        Long patientId,
        String patientName,
        String patientEmail,
        String patientPhone,
        NotificationChannel channel,
        ConfirmationStatus status,
        DeliveryStatus deliveryStatus,
        LocalDateTime expiresAt,
        LocalDateTime sentAt,
        LocalDateTime confirmedAt,
        LocalDateTime rejectedAt,
        LocalDateTime cancelledAt,
        Integer retryCount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
