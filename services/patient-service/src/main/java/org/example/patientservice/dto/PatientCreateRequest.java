package org.example.patientservice.dto;

import org.example.patientservice.enums.BloodGroup;
import org.example.patientservice.enums.Gender;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record PatientCreateRequest(
        @NotBlank @Size(max = 150) String fullName,
        @Email @Size(max = 255) String email,
        @NotBlank @Pattern(regexp = "^\\+?[0-9][0-9\\s().-]{6,19}$") String phoneNumber,
        @NotNull Gender gender,
        @NotNull @PastOrPresent LocalDate dateOfBirth,
        @Size(max = 500) String address,
        BloodGroup bloodGroup,
        @Size(max = 5000) String allergies,
        @Size(max = 10000) String medicalNotes,
        @Size(max = 150) String emergencyContactName,
        @Pattern(regexp = "^\\+?[0-9][0-9\\s().-]{6,19}$") String emergencyContactPhone,
        @Size(max = 150) String insuranceProvider,
        @Size(max = 100) String insuranceNumber) {
}
