package org.example.doctorservice.dto;

import org.example.doctorservice.domain.enums.ScheduleStatus;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record ScheduleResponse(
        Long id,
        Long doctorId,
        DayOfWeek dayOfWeek,
        LocalTime startTime,
        LocalTime endTime,
        Integer slotDurationMinutes,
        LocalDate effectiveFrom,
        LocalDate effectiveTo,
        ScheduleStatus status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
