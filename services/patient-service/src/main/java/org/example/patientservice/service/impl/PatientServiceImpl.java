package org.example.patientservice.service.impl;

import org.example.patientservice.dto.PatientCreateRequest;
import org.example.patientservice.dto.AppointmentPatientResponse;
import org.example.patientservice.dto.ConfirmationPatientResponse;
import org.example.patientservice.dto.PatientResponse;
import org.example.patientservice.dto.PatientSearchRequest;
import org.example.patientservice.dto.PatientStatusUpdateRequest;
import org.example.patientservice.dto.PatientUpdateRequest;
import org.example.patientservice.entity.Patient;
import org.example.patientservice.enums.PatientStatus;
import org.example.patientservice.exception.BusinessException;
import org.example.patientservice.exception.DuplicateResourceException;
import org.example.patientservice.exception.InvalidRequestException;
import org.example.patientservice.exception.ResourceNotFoundException;
import org.example.patientservice.mapper.PatientMapper;
import org.example.patientservice.repository.PatientRepository;
import org.example.patientservice.repository.PatientSpecifications;
import org.example.patientservice.service.PatientCodeGenerator;
import org.example.patientservice.service.PatientService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Set;

@Service
public class PatientServiceImpl implements PatientService {
    private static final Set<String> SORTABLE_FIELDS =
            Set.of("fullName", "patientCode", "email", "phoneNumber", "dateOfBirth", "createdAt", "updatedAt", "id");

    private final PatientRepository patientRepository;
    private final PatientMapper patientMapper;
    private final PatientCodeGenerator patientCodeGenerator;

    public PatientServiceImpl(PatientRepository patientRepository,
                              PatientMapper patientMapper,
                              PatientCodeGenerator patientCodeGenerator) {
        this.patientRepository = patientRepository;
        this.patientMapper = patientMapper;
        this.patientCodeGenerator = patientCodeGenerator;
    }

    @Override
    @Transactional
    public PatientResponse create(PatientCreateRequest request) {
        ensurePhoneAvailable(request.phoneNumber(), null);
        ensureEmailAvailable(request.email(), null);
        Patient patient = patientMapper.toEntity(request, patientCodeGenerator.generate());
        return patientMapper.toResponse(patientRepository.save(patient));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PatientResponse> search(PatientSearchRequest request) {
        if (!SORTABLE_FIELDS.contains(request.getSortBy())) {
            throw new InvalidRequestException("sortBy must be one of: " + String.join(", ", SORTABLE_FIELDS));
        }
        Sort.Direction direction;
        try {
            direction = Sort.Direction.fromString(request.getSortDirection());
        } catch (IllegalArgumentException ex) {
            throw new InvalidRequestException("sortDirection must be ASC or DESC");
        }
        if (request.getDateOfBirthFrom() != null
                && request.getDateOfBirthTo() != null
                && request.getDateOfBirthFrom().isAfter(request.getDateOfBirthTo())) {
            throw new InvalidRequestException("dateOfBirthFrom must be before or equal to dateOfBirthTo");
        }
        PageRequest pageable = PageRequest.of(request.getPage(), request.getSize(),
                Sort.by(direction, request.getSortBy()));
        return patientRepository.findAll(
                PatientSpecifications.search(
                        blankToNull(request.getKeyword()),
                        blankToNull(request.getPatientCode()),
                        blankToNull(request.getEmail()),
                        blankToNull(request.getPhoneNumber()),
                        request.getGender(),
                        request.getStatus(),
                        request.getBloodGroup(),
                        request.getDateOfBirthFrom(),
                        request.getDateOfBirthTo()),
                pageable).map(patientMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public PatientResponse getById(Long id) {
        return patientMapper.toResponse(findPatient(id));
    }

    @Override
    @Transactional(readOnly = true)
    public PatientResponse getByCode(String patientCode) {
        Patient patient = patientRepository.findByPatientCodeIgnoreCaseAndStatusNot(
                        patientCode, PatientStatus.DELETED)
                .orElseThrow(() -> new ResourceNotFoundException("Patient code " + patientCode + " was not found"));
        return patientMapper.toResponse(patient);
    }

    @Override
    @Transactional
    public PatientResponse update(Long id, PatientUpdateRequest request) {
        Patient patient = findPatient(id);
        ensureEmailAvailable(request.email(), id);
        ensurePhoneAvailable(request.phoneNumber(), id);
        patientMapper.update(patient, request);
        return patientMapper.toResponse(patientRepository.saveAndFlush(patient));
    }

    @Override
    @Transactional
    public PatientResponse updateStatus(Long id, PatientStatusUpdateRequest request) {
        Patient patient = findPatient(id);
        if (request.status() == PatientStatus.DELETED) {
            throw new BusinessException("Use DELETE /api/v1/patients/{id} to soft-delete a patient");
        }
        patient.setStatus(request.status());
        return patientMapper.toResponse(patientRepository.saveAndFlush(patient));
    }

    @Override
    @Transactional(readOnly = true)
    public AppointmentPatientResponse getAppointmentProfile(Long id) {
        return patientMapper.toAppointmentResponse(findPatient(id));
    }

    @Override
    @Transactional(readOnly = true)
    public ConfirmationPatientResponse getConfirmationProfile(Long id) {
        return patientMapper.toConfirmationResponse(findPatient(id));
    }

    @Override
    @Transactional
    public void softDelete(Long id) {
        Patient patient = findPatient(id);
        patient.setStatus(PatientStatus.DELETED);
        patient.setDeletedAt(LocalDateTime.now());
        patientRepository.save(patient);
    }

    private Patient findPatient(Long id) {
        return patientRepository.findByIdAndStatusNot(id, PatientStatus.DELETED)
                .orElseThrow(() -> new ResourceNotFoundException("Patient " + id + " was not found"));
    }

    private void ensureEmailAvailable(String email, Long excludedId) {
        if (email == null || email.isBlank()) {
            return;
        }
        String normalized = email.trim();
        boolean exists = excludedId == null
                ? patientRepository.existsByEmailIgnoreCase(normalized)
                : patientRepository.existsByEmailIgnoreCaseAndIdNot(normalized, excludedId);
        if (exists) {
            throw new DuplicateResourceException("Email is already in use");
        }
    }

    private void ensurePhoneAvailable(String phoneNumber, Long excludedId) {
        boolean exists = excludedId == null
                ? patientRepository.existsByPhoneNumberIgnoreCase(phoneNumber.trim())
                : patientRepository.existsByPhoneNumberIgnoreCaseAndIdNot(phoneNumber.trim(), excludedId);
        if (exists) {
            throw new DuplicateResourceException("Phone number is already in use");
        }
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
