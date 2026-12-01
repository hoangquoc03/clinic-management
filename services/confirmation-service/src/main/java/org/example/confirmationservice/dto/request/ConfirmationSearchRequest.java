package org.example.confirmationservice.dto.request;

import jakarta.validation.constraints.Min;
import org.example.confirmationservice.domain.enums.ConfirmationStatus;
import org.example.confirmationservice.domain.enums.DeliveryStatus;
import org.example.confirmationservice.domain.enums.NotificationChannel;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

public record ConfirmationSearchRequest(
        @Min(0) Integer page,
        @Min(1) Integer size,
        String sortBy,
        String sortDirection,
        ConfirmationStatus status,
        DeliveryStatus deliveryStatus,
        NotificationChannel channel,
        Long appointmentId,
        Long patientId,
        String confirmationCode,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate) {
}
