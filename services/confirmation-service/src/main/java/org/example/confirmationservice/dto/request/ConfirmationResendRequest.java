package org.example.confirmationservice.dto.request;

import jakarta.validation.constraints.NotNull;
import org.example.confirmationservice.domain.enums.NotificationChannel;

public record ConfirmationResendRequest(
        @NotNull(message = "Channel is required")
        NotificationChannel channel) {
}
