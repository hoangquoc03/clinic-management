package org.example.confirmationservice.dto.request;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.example.confirmationservice.domain.enums.NotificationChannel;

import java.time.LocalDateTime;

public record ConfirmationCreateRequest(
        @NotNull(message = "Appointment ID is required")
        @Positive(message = "Appointment ID must be greater than 0")
        Long appointmentId,
        @NotNull(message = "Channel is required")
        NotificationChannel channel,
        @NotNull(message = "Expiration time is required")
        @Future(message = "Expiration time must be in the future")
        LocalDateTime expiresAt) {
}
