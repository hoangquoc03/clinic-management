package org.example.doctorservice.service;

import org.example.doctorservice.domain.entity.Doctor;
import org.example.doctorservice.domain.entity.DoctorLeave;
import org.example.doctorservice.domain.enums.LeaveStatus;
import org.example.doctorservice.dto.LeaveCreateRequest;
import org.example.doctorservice.dto.LeaveResponse;
import org.example.doctorservice.exception.BusinessException;
import org.example.doctorservice.exception.InvalidRequestException;
import org.example.doctorservice.exception.ResourceNotFoundException;
import org.example.doctorservice.mapper.DoctorMapper;
import org.example.doctorservice.repository.DoctorLeaveRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class DoctorLeaveServiceImpl implements DoctorLeaveService {

    private final DoctorServiceImpl doctorService;
    private final DoctorLeaveRepository leaveRepository;
    private final DoctorMapper doctorMapper;

    public DoctorLeaveServiceImpl(
            DoctorServiceImpl doctorService,
            DoctorLeaveRepository leaveRepository,
            DoctorMapper doctorMapper) {
        this.doctorService = doctorService;
        this.leaveRepository = leaveRepository;
        this.doctorMapper = doctorMapper;
    }

    @Override
    @Transactional
    public LeaveResponse create(Long doctorId, LeaveCreateRequest request) {
        Doctor doctor = doctorService.requireExistingDoctor(doctorId);
        validatePeriod(request.startDateTime(), request.endDateTime());
        if (leaveRepository.hasOverlappingActiveLeave(
                doctorId, request.startDateTime(), request.endDateTime(), null, LeaveStatus.ACTIVE)) {
            throw new BusinessException("The leave period overlaps an existing active leave");
        }
        DoctorLeave leave = doctorMapper.toEntity(request, doctor);
        return doctorMapper.toResponse(leaveRepository.saveAndFlush(leave));
    }

    @Override
    @Transactional(readOnly = true)
    public java.util.List<LeaveResponse> list(Long doctorId) {
        doctorService.requireExistingDoctor(doctorId);
        return leaveRepository.findByDoctorIdOrderByStartDateTimeDesc(doctorId)
                .stream().map(doctorMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public LeaveResponse get(Long doctorId, Long leaveId) {
        doctorService.requireExistingDoctor(doctorId);
        return doctorMapper.toResponse(findLeave(doctorId, leaveId));
    }

    @Override
    @Transactional
    public LeaveResponse cancel(Long doctorId, Long leaveId) {
        doctorService.requireExistingDoctor(doctorId);
        DoctorLeave leave = findLeave(doctorId, leaveId);
        if (leave.getStatus() != LeaveStatus.ACTIVE) {
            throw new BusinessException("Only an active leave can be cancelled");
        }
        leave.setStatus(LeaveStatus.CANCELLED);
        return doctorMapper.toResponse(leaveRepository.saveAndFlush(leave));
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isOnLeave(Long doctorId, LocalDateTime at) {
        doctorService.requireExistingDoctor(doctorId);
        return leaveRepository.isOnActiveLeave(doctorId, at, LeaveStatus.ACTIVE);
    }

    private DoctorLeave findLeave(Long doctorId, Long leaveId) {
        return leaveRepository.findByIdAndDoctorId(leaveId, doctorId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Leave " + leaveId + " was not found for doctor " + doctorId));
    }

    private void validatePeriod(LocalDateTime startDateTime, LocalDateTime endDateTime) {
        if (!startDateTime.isBefore(endDateTime)) {
            throw new InvalidRequestException("startDateTime must be before endDateTime");
        }
    }
}
