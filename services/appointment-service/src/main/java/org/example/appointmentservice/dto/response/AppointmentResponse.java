package org.example.appointmentservice.dto.response;

import org.example.appointmentservice.enums.AppointmentStatus;
import org.example.appointmentservice.enums.AppointmentType;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record AppointmentResponse(
        Long id,
        String appointmentCode,
        Long patientId,
        String patientCode,
        String patientName,
        String patientPhone,
        String patientEmail,
        Long doctorId,
        String doctorName,
        String doctorSpecialty,
        LocalDate appointmentDate,
        LocalTime startTime,
        LocalTime endTime,
        Integer durationMinutes,
        AppointmentType appointmentType,
        String reasonForVisit,
        String symptoms,
        String notes,
        AppointmentStatus status,
        String cancellationReason,
        LocalDateTime cancelledAt,
        LocalDateTime confirmedAt,
        LocalDateTime checkedInAt,
        LocalDateTime completedAt,
        LocalDateTime noShowAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}
