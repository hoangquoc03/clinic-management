package org.example.appointmentservice.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RejectAppointmentRequest(
        @NotBlank @Size(max = 1000) String reason
) {}
