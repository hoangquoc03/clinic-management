package org.example.patientservice.service;

import org.example.patientservice.dto.PatientCreateRequest;
import org.example.patientservice.dto.AppointmentPatientResponse;
import org.example.patientservice.dto.ConfirmationPatientResponse;
import org.example.patientservice.dto.PatientResponse;
import org.example.patientservice.dto.PatientSearchRequest;
import org.example.patientservice.dto.PatientStatusUpdateRequest;
import org.example.patientservice.dto.PatientUpdateRequest;
import org.springframework.data.domain.Page;

public interface PatientService {
    PatientResponse create(PatientCreateRequest request);
    Page<PatientResponse> search(PatientSearchRequest request);
    PatientResponse getById(Long id);
    PatientResponse getByCode(String patientCode);
    PatientResponse update(Long id, PatientUpdateRequest request);
    PatientResponse updateStatus(Long id, PatientStatusUpdateRequest request);
    AppointmentPatientResponse getAppointmentProfile(Long id);
    ConfirmationPatientResponse getConfirmationProfile(Long id);
    void softDelete(Long id);
}
