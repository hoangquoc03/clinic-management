package org.example.confirmationservice.dto.request;

import jakarta.validation.constraints.Size;

public record ConfirmationCancelRequest(
        @Size(max = 500, message = "Reason must not exceed 500 characters")
        String reason) {
}
