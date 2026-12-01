package org.example.doctorservice.dto;

import org.example.doctorservice.domain.enums.DoctorStatus;
import org.example.doctorservice.domain.enums.Gender;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record DoctorResponse(
        Long id,
        String doctorCode,
        String fullName,
        String email,
        String phoneNumber,
        Gender gender,
        LocalDate dateOfBirth,
        String specialty,
        String qualification,
        Integer yearsOfExperience,
        String description,
        String avatarUrl,
        DoctorStatus status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
