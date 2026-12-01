package org.example.confirmationservice.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ConfirmationRejectRequest(
        @NotBlank(message = "Confirmation token is required")
        String confirmationToken,
        @Size(max = 500, message = "Reason must not exceed 500 characters")
        String reason) {
}
