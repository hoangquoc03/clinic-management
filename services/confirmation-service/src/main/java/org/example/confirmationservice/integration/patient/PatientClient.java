package org.example.confirmationservice.integration.patient;

public interface PatientClient {
    PatientDetails getPatient(Long patientId);
}
