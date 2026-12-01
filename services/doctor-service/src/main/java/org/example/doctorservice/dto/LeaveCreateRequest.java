package org.example.doctorservice.dto;

import org.example.doctorservice.domain.enums.LeaveType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record LeaveCreateRequest(
        @NotNull LocalDateTime startDateTime,
        @NotNull LocalDateTime endDateTime,
        @NotBlank @Size(max = 1000) String reason,
        @NotNull LeaveType leaveType) {
}
