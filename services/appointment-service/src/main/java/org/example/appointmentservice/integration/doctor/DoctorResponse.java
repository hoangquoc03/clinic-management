package org.example.appointmentservice.integration.doctor;

public record DoctorResponse(
        Long id,
        String fullName,
        String name,
        String specialty,
        String status
) {}
