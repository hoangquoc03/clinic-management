package org.example.patientservice.dto;

import org.example.patientservice.enums.PatientStatus;
import jakarta.validation.constraints.NotNull;

public record PatientStatusUpdateRequest(
        @NotNull PatientStatus status) {
}
