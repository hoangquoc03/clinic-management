package org.example.confirmationservice.dto.response;

import org.example.confirmationservice.domain.enums.ConfirmationStatus;
import org.example.confirmationservice.domain.enums.DeliveryStatus;

import java.time.LocalDateTime;

public record ConfirmationStatusResponse(
        Long confirmationId,
        Long appointmentId,
        ConfirmationStatus status,
        DeliveryStatus deliveryStatus,
        LocalDateTime confirmedAt) {
}
