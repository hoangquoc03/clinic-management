package org.example.patientservice.mapper;

import org.example.patientservice.dto.PatientCreateRequest;
import org.example.patientservice.dto.AppointmentPatientResponse;
import org.example.patientservice.dto.ConfirmationPatientResponse;
import org.example.patientservice.dto.PatientResponse;
import org.example.patientservice.dto.PatientUpdateRequest;
import org.example.patientservice.entity.Patient;
import org.example.patientservice.enums.PatientStatus;
import org.springframework.stereotype.Component;

@Component
public class PatientMapper {
    public Patient toEntity(PatientCreateRequest request, String patientCode) {
        Patient patient = new Patient();
        patient.setPatientCode(patientCode);
        patient.setStatus(PatientStatus.ACTIVE);
        update(patient, request);
        return patient;
    }

    public void update(Patient patient, PatientUpdateRequest request) {
        patient.setFullName(trim(request.fullName()));
        patient.setEmail(blankToNull(request.email()));
        patient.setPhoneNumber(trim(request.phoneNumber()));
        patient.setGender(request.gender());
        patient.setDateOfBirth(request.dateOfBirth());
        patient.setAddress(trim(request.address()));
        patient.setBloodGroup(request.bloodGroup());
        patient.setAllergies(trim(request.allergies()));
        patient.setMedicalNotes(trim(request.medicalNotes()));
        patient.setEmergencyContactName(trim(request.emergencyContactName()));
        patient.setEmergencyContactPhone(trim(request.emergencyContactPhone()));
        patient.setInsuranceProvider(trim(request.insuranceProvider()));
        patient.setInsuranceNumber(trim(request.insuranceNumber()));
    }

    public void update(Patient patient, PatientCreateRequest request) {
        patient.setFullName(trim(request.fullName()));
        patient.setEmail(blankToNull(request.email()));
        patient.setPhoneNumber(trim(request.phoneNumber()));
        patient.setGender(request.gender());
        patient.setDateOfBirth(request.dateOfBirth());
        patient.setAddress(trim(request.address()));
        patient.setBloodGroup(request.bloodGroup());
        patient.setAllergies(trim(request.allergies()));
        patient.setMedicalNotes(trim(request.medicalNotes()));
        patient.setEmergencyContactName(trim(request.emergencyContactName()));
        patient.setEmergencyContactPhone(trim(request.emergencyContactPhone()));
        patient.setInsuranceProvider(trim(request.insuranceProvider()));
        patient.setInsuranceNumber(trim(request.insuranceNumber()));
    }

    public PatientResponse toResponse(Patient patient) {
        return new PatientResponse(
                patient.getId(), patient.getPatientCode(), patient.getFullName(), patient.getEmail(),
                patient.getPhoneNumber(), patient.getStatus());
    }

    public AppointmentPatientResponse toAppointmentResponse(Patient patient) {
        return new AppointmentPatientResponse(
                patient.getId(), patient.getPatientCode(), patient.getFullName(),
                patient.getEmail(), patient.getPhoneNumber(), patient.getStatus());
    }

    public ConfirmationPatientResponse toConfirmationResponse(Patient patient) {
        return new ConfirmationPatientResponse(
                patient.getId(), patient.getFullName(),
                patient.getEmail(), patient.getPhoneNumber(), patient.getStatus());
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }

    private String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
