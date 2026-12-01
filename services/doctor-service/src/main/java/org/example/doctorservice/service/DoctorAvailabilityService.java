package org.example.doctorservice.service;

import org.example.doctorservice.dto.AvailabilityResponse;

import java.time.LocalDateTime;

public interface DoctorAvailabilityService {

    AvailabilityResponse check(Long doctorId, LocalDateTime startDateTime, LocalDateTime endDateTime);
}
