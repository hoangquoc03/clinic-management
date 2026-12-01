package org.example.patientservice.dto;

import org.example.patientservice.enums.PatientStatus;

public record ConfirmationPatientResponse(
        Long id,
        String fullName,
        String email,
        String phoneNumber,
        PatientStatus status) {
}
