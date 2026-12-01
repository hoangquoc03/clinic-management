package org.example.appointmentservice.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.example.appointmentservice.enums.AppointmentType;

public record UpdateAppointmentRequest(
        AppointmentType appointmentType,
        @NotBlank @Size(max = 1000) String reasonForVisit,
        @Size(max = 2000) String symptoms,
        @Size(max = 2000) String notes
) {}
