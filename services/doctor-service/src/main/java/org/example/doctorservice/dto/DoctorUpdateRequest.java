package org.example.doctorservice.dto;

import org.example.doctorservice.domain.enums.DoctorStatus;
import org.example.doctorservice.domain.enums.Gender;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record DoctorUpdateRequest(
        @NotBlank @Size(max = 30) String doctorCode,
        @NotBlank @Size(max = 150) String fullName,
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Pattern(regexp = "^\\+?[0-9][0-9\\s().-]{6,19}$") String phoneNumber,
        @NotNull Gender gender,
        LocalDate dateOfBirth,
        @NotBlank @Size(max = 120) String specialty,
        @Size(max = 200) String qualification,
        @NotNull @Min(0) Integer yearsOfExperience,
        String description,
        @Size(max = 2048) String avatarUrl,
        @NotNull DoctorStatus status) {
}
