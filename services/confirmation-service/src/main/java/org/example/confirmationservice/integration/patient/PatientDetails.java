package org.example.confirmationservice.integration.patient;

public record PatientDetails(
        Long id,
        String fullName,
        String email,
        String phoneNumber,
        String status) {
}
