package org.example.appointmentservice.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CancelAppointmentRequest(
        @NotBlank @Size(max = 1000) String reason,
        @Size(max = 200) String cancelledBy
) {}
