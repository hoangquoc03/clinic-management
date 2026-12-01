package org.example.appointmentservice.integration.patient;

public record PatientResponse(
        Long id,
        String patientCode,
        String fullName,
        String email,
        String phoneNumber,
        String status
) {}
