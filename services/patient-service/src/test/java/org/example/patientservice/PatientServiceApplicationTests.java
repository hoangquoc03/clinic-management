package org.example.patientservice;

import org.example.patientservice.dto.PatientCreateRequest;
import org.example.patientservice.dto.PatientStatusUpdateRequest;
import org.example.patientservice.dto.PatientUpdateRequest;
import org.example.patientservice.entity.Patient;
import org.example.patientservice.enums.Gender;
import org.example.patientservice.enums.PatientStatus;
import org.example.patientservice.exception.DuplicateResourceException;
import org.example.patientservice.exception.ResourceNotFoundException;
import org.example.patientservice.mapper.PatientMapper;
import org.example.patientservice.repository.PatientRepository;
import org.example.patientservice.service.PatientCodeGenerator;
import org.example.patientservice.service.impl.PatientServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PatientServiceApplicationTests {

    @Mock
    private PatientRepository patientRepository;

    private PatientServiceImpl patientService;
    private PatientCodeGenerator patientCodeGenerator;

    @BeforeEach
    void setUp() {
        PatientMapper patientMapper = new PatientMapper();
        patientCodeGenerator = new PatientCodeGenerator(patientRepository);
        patientService = new PatientServiceImpl(patientRepository, patientMapper, patientCodeGenerator);
    }

    @Test
    void createRejectsDuplicatePhone() {
        PatientCreateRequest request = validCreateRequest();
        when(patientRepository.existsByPhoneNumberIgnoreCase("+84901234567")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> patientService.create(request));
        verify(patientRepository, never()).save(any(Patient.class));
    }

    @Test
    void createAcceptsNullEmailAndDefaultsToActive() {
        PatientCreateRequest request = validCreateRequest();
        when(patientRepository.existsByPhoneNumberIgnoreCase("+84901234567")).thenReturn(false);
        when(patientRepository.save(any(Patient.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = patientService.create(request);

        assertEquals(PatientStatus.ACTIVE, response.status());
        verify(patientRepository).save(any(Patient.class));
    }

    @Test
    void getByIdRejectsDeletedPatient() {
        when(patientRepository.findByIdAndStatusNot(10L, PatientStatus.DELETED))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> patientService.getById(10L));
    }

    @Test
    void statusUpdateRejectsDeletedPatientStatus() {
        when(patientRepository.findByIdAndStatusNot(10L, PatientStatus.DELETED))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> patientService.updateStatus(10L,
                        new PatientStatusUpdateRequest(PatientStatus.DELETED)));
    }

    @Test
    void softDeleteSetsDeletedStatus() {
        Patient patient = new Patient();
        when(patientRepository.findByIdAndStatusNot(10L, PatientStatus.DELETED))
                .thenReturn(Optional.of(patient));

        patientService.softDelete(10L);

        assertEquals(PatientStatus.DELETED, patient.getStatus());
        assertNotNull(patient.getDeletedAt());
        verify(patientRepository).save(patient);
    }

    @Test
    void updateRejectsDeletedPatient() {
        when(patientRepository.findByIdAndStatusNot(10L, PatientStatus.DELETED))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> patientService.update(10L, validUpdateRequest()));
    }

    @Test
    void updateStatusAllowsInactiveToActive() {
        Patient patient = new Patient();
        patient.setStatus(PatientStatus.INACTIVE);
        when(patientRepository.findByIdAndStatusNot(10L, PatientStatus.DELETED))
                .thenReturn(Optional.of(patient));
        when(patientRepository.saveAndFlush(patient)).thenReturn(patient);

        var response = patientService.updateStatus(
                10L, new PatientStatusUpdateRequest(PatientStatus.ACTIVE));

        assertEquals(PatientStatus.ACTIVE, response.status());
    }

    private PatientCreateRequest validCreateRequest() {
        return new PatientCreateRequest(
                "Test Patient", null, "+84901234567", Gender.OTHER,
                LocalDate.of(1990, 1, 1), null, null, null, null,
                null, null, null, null);
    }

    private PatientUpdateRequest validUpdateRequest() {
        return new PatientUpdateRequest(
                "Test Patient", null, "+84901234567", Gender.OTHER,
                LocalDate.of(1990, 1, 1), null, null, null, null,
                null, null, null, null);
    }

}
