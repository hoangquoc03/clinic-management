package org.example.confirmationservice.dto.request;

import jakarta.validation.constraints.NotBlank;

public record ConfirmationConfirmRequest(
        @NotBlank(message = "Confirmation token is required")
        String confirmationToken) {
}
