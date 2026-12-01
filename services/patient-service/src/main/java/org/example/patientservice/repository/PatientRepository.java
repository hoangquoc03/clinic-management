package org.example.patientservice.repository;

import org.example.patientservice.entity.Patient;
import org.example.patientservice.enums.PatientStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface PatientRepository extends JpaRepository<Patient, Long>, JpaSpecificationExecutor<Patient> {
    Optional<Patient> findByIdAndStatusNot(Long id, PatientStatus status);
    Optional<Patient> findByPatientCodeIgnoreCaseAndStatusNot(String patientCode, PatientStatus status);
    boolean existsByPatientCodeIgnoreCase(String patientCode);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByPhoneNumberIgnoreCase(String phoneNumber);
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);
    boolean existsByPhoneNumberIgnoreCaseAndIdNot(String phoneNumber, Long id);
}
