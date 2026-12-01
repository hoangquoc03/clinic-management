package org.example.appointmentservice.dto.response;

import org.example.appointmentservice.enums.AppointmentStatus;

import java.time.LocalDateTime;

public record AppointmentStatusResponse(
        Long id,
        String appointmentCode,
        AppointmentStatus status,
        LocalDateTime confirmedAt,
        LocalDateTime checkedInAt,
        LocalDateTime completedAt,
        LocalDateTime cancelledAt,
        LocalDateTime noShowAt,
        LocalDateTime updatedAt
) {}
