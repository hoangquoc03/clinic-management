package org.example.doctorservice.dto;

import java.time.LocalDateTime;

public record AvailabilityResponse(
        Long doctorId,
        LocalDateTime startDateTime,
        LocalDateTime endDateTime,
        boolean available,
        String reason) {
}
