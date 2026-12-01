package org.example.confirmationservice.integration.appointment;

public record AppointmentDetails(
        Long id,
        Long patientId,
        String status,
        Boolean cancelled) {
}
