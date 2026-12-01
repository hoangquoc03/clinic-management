package org.example.doctorservice.service;

import org.example.doctorservice.domain.entity.Doctor;
import org.example.doctorservice.domain.enums.DoctorStatus;
import org.example.doctorservice.dto.DoctorCreateRequest;
import org.example.doctorservice.dto.DoctorResponse;
import org.example.doctorservice.dto.DoctorSearchRequest;
import org.example.doctorservice.dto.DoctorUpdateRequest;
import org.example.doctorservice.exception.BusinessException;
import org.example.doctorservice.exception.DuplicateResourceException;
import org.example.doctorservice.exception.InvalidRequestException;
import org.example.doctorservice.exception.ResourceNotFoundException;
import org.example.doctorservice.mapper.DoctorMapper;
import org.example.doctorservice.repository.DoctorRepository;
import org.example.doctorservice.repository.DoctorSpecifications;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Set;

@Service
public class DoctorServiceImpl implements DoctorService {

    private static final Set<String> SORTABLE_FIELDS =
            Set.of("fullName", "doctorCode", "specialty", "yearsOfExperience", "createdAt", "id");

    private final DoctorRepository doctorRepository;
    private final DoctorMapper doctorMapper;

    public DoctorServiceImpl(DoctorRepository doctorRepository, DoctorMapper doctorMapper) {
        this.doctorRepository = doctorRepository;
        this.doctorMapper = doctorMapper;
    }

    @Override
    @Transactional
    public DoctorResponse create(DoctorCreateRequest request) {
        ensureDoctorCodeAvailable(request.doctorCode(), null);
        ensureEmailAvailable(request.email(), null);
        return doctorMapper.toResponse(doctorRepository.save(doctorMapper.toEntity(request)));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<DoctorResponse> search(DoctorSearchRequest request) {
        if (!SORTABLE_FIELDS.contains(request.getSortBy())) {
            throw new InvalidRequestException("sortBy must be one of: " + String.join(", ", SORTABLE_FIELDS));
        }
        Sort.Direction direction;
        try {
            direction = Sort.Direction.fromString(request.getSortDirection());
        } catch (IllegalArgumentException ex) {
            throw new InvalidRequestException("sortDirection must be ASC or DESC");
        }
        return doctorRepository.findAll(
                        DoctorSpecifications.search(
                                blankToNull(request.getName()),
                                blankToNull(request.getSpecialty()),
                                request.getStatus()),
                        PageRequest.of(request.getPage(), request.getSize(),
                                Sort.by(direction, request.getSortBy())))
                .map(doctorMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public DoctorResponse getById(Long id) {
        return doctorMapper.toResponse(findDoctor(id));
    }

    @Override
    @Transactional
    public DoctorResponse update(Long id, DoctorUpdateRequest request) {
        Doctor doctor = findDoctor(id);
        if (request.status() == DoctorStatus.DELETED) {
            throw new BusinessException("Use DELETE /doctors/{id} to soft-delete a doctor");
        }
        ensureDoctorCodeAvailable(request.doctorCode(), id);
        ensureEmailAvailable(request.email(), id);
        doctorMapper.update(doctor, request);
        return doctorMapper.toResponse(doctorRepository.saveAndFlush(doctor));
    }

    @Override
    @Transactional
    public void softDelete(Long id) {
        Doctor doctor = findDoctor(id);
        doctor.setStatus(DoctorStatus.DELETED);
        doctor.setDeletedAt(LocalDateTime.now());
        doctorRepository.save(doctor);
    }

    @Transactional(readOnly = true)
    public Doctor requireActiveDoctor(Long id) {
        Doctor doctor = findDoctor(id);
        if (doctor.getStatus() != DoctorStatus.ACTIVE) {
            throw new BusinessException("Schedules can only be managed for active doctors");
        }
        return doctor;
    }

    @Transactional(readOnly = true)
    public Doctor requireExistingDoctor(Long id) {
        return findDoctor(id);
    }

    private Doctor findDoctor(Long id) {
        return doctorRepository.findByIdAndStatusNot(id, DoctorStatus.DELETED)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor " + id + " was not found"));
    }

    private void ensureDoctorCodeAvailable(String doctorCode, Long excludedId) {
        boolean exists = excludedId == null
                ? doctorRepository.existsByDoctorCodeIgnoreCase(doctorCode)
                : doctorRepository.existsByDoctorCodeIgnoreCaseAndIdNot(doctorCode, excludedId);
        if (exists) {
            throw new DuplicateResourceException("Doctor code is already in use");
        }
    }

    private void ensureEmailAvailable(String email, Long excludedId) {
        boolean exists = excludedId == null
                ? doctorRepository.existsByEmailIgnoreCase(email)
                : doctorRepository.existsByEmailIgnoreCaseAndIdNot(email, excludedId);
        if (exists) {
            throw new DuplicateResourceException("Email is already in use");
        }
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
