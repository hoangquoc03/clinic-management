package org.example.appointmentservice.dto.response;

import org.example.appointmentservice.enums.AppointmentStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record AppointmentHistoryResponse(
        Long id,
        String action,
        AppointmentStatus oldStatus,
        AppointmentStatus newStatus,
        LocalDate oldAppointmentDate,
        LocalTime oldStartTime,
        LocalTime oldEndTime,
        LocalDate newAppointmentDate,
        LocalTime newStartTime,
        LocalTime newEndTime,
        String changedBy,
        String description,
        LocalDateTime createdAt
) {}
