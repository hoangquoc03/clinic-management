package org.example.appointmentservice.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.example.appointmentservice.enums.AppointmentType;

import java.time.LocalDate;
import java.time.LocalTime;

public record CreateAppointmentRequest(
        @NotNull Long patientId,
        @NotNull Long doctorId,
        @NotNull LocalDate appointmentDate,
        @NotNull LocalTime startTime,
        @NotNull LocalTime endTime,
        @Positive Integer durationMinutes,
        @NotNull AppointmentType appointmentType,
        @NotBlank @Size(max = 1000) String reasonForVisit,
        @Size(max = 2000) String symptoms,
        @Size(max = 2000) String notes
) {}
