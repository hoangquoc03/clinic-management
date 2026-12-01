package org.example.patientservice.dto;

import org.example.patientservice.enums.PatientStatus;

public record AppointmentPatientResponse(
        Long id,
        String patientCode,
        String fullName,
        String email,
        String phoneNumber,
        PatientStatus status) {
}
