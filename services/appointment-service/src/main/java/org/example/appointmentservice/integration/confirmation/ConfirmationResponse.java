package org.example.appointmentservice.integration.confirmation;

public record ConfirmationResponse(
        Long id,
        String confirmationCode,
        String status
) {}
