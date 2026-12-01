package org.example.appointmentservice.integration.confirmation;

public record ConfirmationRequest(
        Long appointmentId,
        String appointmentCode,
        Long patientId,
        String patientName,
        String patientEmail,
        String patientPhone,
        Long doctorId,
        String doctorName,
        java.time.LocalDate appointmentDate,
        java.time.LocalTime startTime,
        java.time.LocalTime endTime,
        String status
) {}
