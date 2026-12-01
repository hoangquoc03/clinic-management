package org.example.doctorservice.dto;

import org.example.doctorservice.domain.enums.ScheduleStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;

public record ScheduleUpdateRequest(
        @NotNull DayOfWeek dayOfWeek,
        @NotNull LocalTime startTime,
        @NotNull LocalTime endTime,
        @NotNull @Min(1) Integer slotDurationMinutes,
        @NotNull LocalDate effectiveFrom,
        LocalDate effectiveTo,
        @NotNull ScheduleStatus status) {
}
