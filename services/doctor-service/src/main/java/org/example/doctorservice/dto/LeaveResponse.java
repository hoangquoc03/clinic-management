package org.example.doctorservice.dto;

import org.example.doctorservice.domain.enums.LeaveStatus;
import org.example.doctorservice.domain.enums.LeaveType;

import java.time.LocalDateTime;

public record LeaveResponse(
        Long id,
        Long doctorId,
        LocalDateTime startDateTime,
        LocalDateTime endDateTime,
        String reason,
        LeaveType leaveType,
        LeaveStatus status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
