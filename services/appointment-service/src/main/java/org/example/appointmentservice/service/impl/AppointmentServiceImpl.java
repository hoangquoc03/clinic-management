package org.example.appointmentservice.service.impl;

import org.example.appointmentservice.dto.request.CreateAppointmentRequest;
import org.example.appointmentservice.dto.request.UpdateAppointmentRequest;
import org.example.appointmentservice.dto.request.CancelAppointmentRequest;
import org.example.appointmentservice.dto.request.RejectAppointmentRequest;
import org.example.appointmentservice.dto.request.RescheduleAppointmentRequest;
import org.example.appointmentservice.dto.response.AppointmentResponse;
import org.example.appointmentservice.dto.response.AppointmentHistoryResponse;
import org.example.appointmentservice.dto.response.AppointmentStatusResponse;
import org.example.appointmentservice.dto.response.PageResponse;
import org.example.appointmentservice.entity.Appointment;
import org.example.appointmentservice.entity.AppointmentBookingLock;
import org.example.appointmentservice.entity.AppointmentHistory;
import org.example.appointmentservice.entity.AppointmentIdempotencyRecord;
import org.example.appointmentservice.enums.AppointmentStatus;
import org.example.appointmentservice.enums.AppointmentType;
import org.example.appointmentservice.exception.BusinessException;
import org.example.appointmentservice.exception.AppointmentConflictException;
import org.example.appointmentservice.exception.DuplicateResourceException;
import org.example.appointmentservice.exception.ResourceNotFoundException;
import org.example.appointmentservice.integration.doctor.DoctorAvailabilityResponse;
import org.example.appointmentservice.integration.doctor.DoctorResponse;
import org.example.appointmentservice.integration.doctor.DoctorServiceClient;
import org.example.appointmentservice.integration.patient.PatientResponse;
import org.example.appointmentservice.integration.patient.PatientServiceClient;
import org.example.appointmentservice.mapper.AppointmentMapper;
import org.example.appointmentservice.repository.AppointmentHistoryRepository;
import org.example.appointmentservice.repository.AppointmentBookingLockRepository;
import org.example.appointmentservice.repository.AppointmentIdempotencyRepository;
import org.example.appointmentservice.repository.AppointmentRepository;
import org.example.appointmentservice.service.AppointmentService;
import org.example.appointmentservice.service.AppointmentStatusTransitionService;
import org.example.appointmentservice.specification.AppointmentSpecification;
import org.example.appointmentservice.util.AppointmentCodeGenerator;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;

@Service
public class AppointmentServiceImpl implements AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final AppointmentHistoryRepository historyRepository;
    private final AppointmentMapper mapper;
    private final AppointmentCodeGenerator codeGenerator;
    private final PatientServiceClient patientServiceClient;
    private final DoctorServiceClient doctorServiceClient;
    private final AppointmentIdempotencyRepository idempotencyRepository;
    private final AppointmentBookingLockRepository bookingLockRepository;
    private final AppointmentStatusTransitionService transitionService;
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    public AppointmentServiceImpl(AppointmentRepository appointmentRepository,
                                  AppointmentHistoryRepository historyRepository,
                                  AppointmentMapper mapper,
                                  AppointmentCodeGenerator codeGenerator,
                                  PatientServiceClient patientServiceClient,
                                  DoctorServiceClient doctorServiceClient,
                                  AppointmentIdempotencyRepository idempotencyRepository,
                                  AppointmentBookingLockRepository bookingLockRepository,
                                  AppointmentStatusTransitionService transitionService) {
        this.appointmentRepository = appointmentRepository;
        this.historyRepository = historyRepository;
        this.mapper = mapper;
        this.codeGenerator = codeGenerator;
        this.patientServiceClient = patientServiceClient;
        this.doctorServiceClient = doctorServiceClient;
        this.idempotencyRepository = idempotencyRepository;
        this.bookingLockRepository = bookingLockRepository;
        this.transitionService = transitionService;
    }

    @Override
    @Transactional
    public AppointmentResponse create(CreateAppointmentRequest request, String idempotencyKey) {
        String requestHash = hashRequest(request);

        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            if (idempotencyKey.length() > 200) {
                throw new BusinessException("Idempotency-Key must not exceed 200 characters");
            }
            var existing = idempotencyRepository.findByIdempotencyKey(idempotencyKey);
            if (existing.isPresent()) {
                var record = existing.get();
                if (record.getExpiresAt().isBefore(LocalDateTime.now())) {
                    idempotencyRepository.delete(record);
                } else {
                    if (!record.getRequestHash().equals(requestHash)) {
                        throw new DuplicateResourceException("Idempotency-Key was already used for a different request");
                    }
                    return appointmentRepository.findById(record.getAppointmentId())
                            .map(mapper::toResponse)
                            .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
                }
            }
        }

        if (!request.startTime().isBefore(request.endTime())) {
            throw new BusinessException("startTime must be before endTime");
        }
        LocalDateTime startDateTime = LocalDateTime.of(request.appointmentDate(), request.startTime());
        LocalDateTime endDateTime = LocalDateTime.of(request.appointmentDate(), request.endTime());
        if (startDateTime.isBefore(LocalDateTime.now(BUSINESS_ZONE))) {
            throw new BusinessException("Appointment cannot be created in the past");
        }

        int duration = request.durationMinutes() != null
                ? request.durationMinutes()
                : (int) Duration.between(request.startTime(), request.endTime()).toMinutes();
        if (duration <= 0 || duration != Duration.between(request.startTime(), request.endTime()).toMinutes()) {
            throw new BusinessException("durationMinutes must match the requested time range");
        }

        PatientResponse patient = patientServiceClient.getPatient(request.patientId());
        if (patient == null || !"ACTIVE".equalsIgnoreCase(patient.status())) {
            throw new BusinessException("Patient is not active");
        }

        DoctorResponse doctor = doctorServiceClient.getDoctor(request.doctorId());
        if (doctor == null || !"ACTIVE".equalsIgnoreCase(doctor.status())) {
            throw new BusinessException("Doctor is not active");
        }
        DoctorAvailabilityResponse availability =
                doctorServiceClient.getAvailability(request.doctorId(), startDateTime, endDateTime);
        if (availability == null || Boolean.FALSE.equals(availability.available())) {
            throw new BusinessException("Doctor is not available for the requested time");
        }

        return createInTransaction(request, idempotencyKey, requestHash, patient, doctor,
                startDateTime, endDateTime, duration);
    }

    @Transactional
    protected AppointmentResponse createInTransaction(CreateAppointmentRequest request, String idempotencyKey,
                                                       String requestHash, PatientResponse patient,
                                                       DoctorResponse doctor, LocalDateTime startDateTime,
                                                       LocalDateTime endDateTime, int duration) {
        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            var existing = idempotencyRepository.findByIdempotencyKey(idempotencyKey);
            if (existing.isPresent()) {
                var record = existing.get();
                return appointmentRepository.findById(record.getAppointmentId())
                        .map(mapper::toResponse)
                        .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
            }
        }

        var bookingLock = bookingLockRepository
                .findByDoctorIdAndAppointmentDate(request.doctorId(), request.appointmentDate())
                .orElseGet(() -> bookingLockRepository.saveAndFlush(
                        new AppointmentBookingLock(request.doctorId(), request.appointmentDate())));

        List<AppointmentStatus> occupying = List.of(
                AppointmentStatus.PENDING,
                AppointmentStatus.CONFIRMED,
                AppointmentStatus.CHECKED_IN,
                AppointmentStatus.IN_PROGRESS
        );
        if (appointmentRepository.existsByDoctorIdAndStatusInAndDeletedAtIsNullAndStartDateTimeLessThanAndEndDateTimeGreaterThan(
                request.doctorId(), occupying, endDateTime, startDateTime)) {
            throw new AppointmentConflictException("Doctor already has an appointment in the requested time");
        }
        if (appointmentRepository.existsByPatientIdAndStatusInAndDeletedAtIsNullAndStartDateTimeLessThanAndEndDateTimeGreaterThan(
                request.patientId(), occupying, endDateTime, startDateTime)) {
            throw new AppointmentConflictException("Patient already has an appointment in the requested time");
        }

        Appointment appointment = new Appointment();
        appointment.setAppointmentCode(codeGenerator.generate());
        appointment.setPatientId(request.patientId());
        appointment.setPatientCode(patient.patientCode());
        appointment.setPatientName(patient.fullName());
        appointment.setPatientPhone(patient.phoneNumber());
        appointment.setPatientEmail(patient.email());
        appointment.setDoctorId(request.doctorId());
        appointment.setDoctorName(doctor.fullName() != null ? doctor.fullName() : doctor.name());
        appointment.setDoctorSpecialty(doctor.specialty());
        appointment.setAppointmentDate(request.appointmentDate());
        appointment.setStartTime(request.startTime());
        appointment.setEndTime(request.endTime());
        appointment.setStartDateTime(startDateTime);
        appointment.setEndDateTime(endDateTime);
        appointment.setDurationMinutes(duration);
        appointment.setAppointmentType(request.appointmentType());
        appointment.setReasonForVisit(request.reasonForVisit());
        appointment.setSymptoms(request.symptoms());
        appointment.setNotes(request.notes());
        appointment.setStatus(AppointmentStatus.PENDING);

        Appointment saved = appointmentRepository.save(appointment);
        AppointmentHistory history = new AppointmentHistory();
        history.setAppointment(saved);
        history.setAction("CREATED");
        history.setNewStatus(AppointmentStatus.PENDING);
        history.setNewAppointmentDate(saved.getAppointmentDate());
        history.setNewStartTime(saved.getStartTime());
        history.setNewEndTime(saved.getEndTime());
        history.setDescription("Appointment created");
        historyRepository.save(history);

        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            idempotencyRepository.save(new AppointmentIdempotencyRecord(
                    idempotencyKey,
                    requestHash,
                    saved.getId(),
                    LocalDateTime.now().plusHours(24)
            ));
        }
        return mapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AppointmentResponse> search(Long patientId, Long doctorId, AppointmentStatus status,
                                                     AppointmentType appointmentType, LocalDate appointmentDate,
                                                     LocalDate startDate, LocalDate endDate, String keyword,
                                                     LocalDateTime createdFrom, LocalDateTime createdTo, Pageable pageable) {
        Page<Appointment> page = appointmentRepository.findAll(
                AppointmentSpecification.search(patientId, doctorId, status, appointmentType, appointmentDate,
                        startDate, endDate, keyword, createdFrom, createdTo),
                pageable
        );
        return toPage(page, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AppointmentResponse> findByPatient(Long patientId, AppointmentStatus status,
                                                            LocalDate startDate, LocalDate endDate, Pageable pageable) {
        return search(patientId, null, status, null, null, startDate, endDate, null, null, null, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AppointmentResponse> findByDoctor(Long doctorId, AppointmentStatus status,
                                                           LocalDate startDate, LocalDate endDate, Pageable pageable) {
        return search(null, doctorId, status, null, null, startDate, endDate, null, null, null, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AppointmentResponse> findByDate(LocalDate date, Pageable pageable) {
        return search(null, null, null, null, date, null, null, null, null, null, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public AppointmentResponse findById(Long id) {
        return mapper.toResponse(findActive(id));
    }

    @Override
    @Transactional(readOnly = true)
    public AppointmentResponse findByCode(String appointmentCode) {
        Appointment appointment = appointmentRepository.findByAppointmentCodeAndDeletedAtIsNull(appointmentCode)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
        return mapper.toResponse(appointment);
    }

    @Override
    @Transactional
    public AppointmentResponse update(Long id, UpdateAppointmentRequest request) {
        Appointment appointment = findActive(id);
        if (appointment.getStatus() == AppointmentStatus.COMPLETED ||
                appointment.getStatus() == AppointmentStatus.CANCELLED ||
                appointment.getStatus() == AppointmentStatus.NO_SHOW) {
            throw new BusinessException("Appointment information cannot be updated in its current status");
        }

        if (request.appointmentType() != null) appointment.setAppointmentType(request.appointmentType());
        appointment.setReasonForVisit(request.reasonForVisit());
        appointment.setSymptoms(request.symptoms());
        appointment.setNotes(request.notes());

        Appointment saved = appointmentRepository.save(appointment);
        AppointmentHistory history = new AppointmentHistory();
        history.setAppointment(saved);
        history.setAction("UPDATED");
        history.setOldStatus(saved.getStatus());
        history.setNewStatus(saved.getStatus());
        history.setDescription("Appointment information updated");
        historyRepository.save(history);
        return mapper.toResponse(saved);
    }

    @Override
    @Transactional
    public void softDelete(Long id) {
        Appointment appointment = findActive(id);
        if (appointment.getStatus() == AppointmentStatus.COMPLETED ||
                appointment.getStatus() == AppointmentStatus.CHECKED_IN ||
                appointment.getStatus() == AppointmentStatus.IN_PROGRESS ||
                appointment.getStatus() == AppointmentStatus.CONFIRMED ||
                appointment.getStatus() == AppointmentStatus.NO_SHOW) {
            throw new BusinessException("Appointment cannot be soft deleted in its current status");
        }
        appointment.setDeletedAt(LocalDateTime.now());
        Appointment saved = appointmentRepository.save(appointment);
        AppointmentHistory history = new AppointmentHistory();
        history.setAppointment(saved);
        history.setAction("SOFT_DELETED");
        history.setOldStatus(saved.getStatus());
        history.setNewStatus(saved.getStatus());
        history.setDescription("Appointment soft deleted");
        historyRepository.save(history);
    }

    @Override
    @Transactional
    public AppointmentResponse confirm(Long id) {
        Appointment appointment = findActive(id);
        AppointmentStatus oldStatus = appointment.getStatus();
        transitionService.validate(oldStatus, AppointmentStatus.CONFIRMED);
        appointment.setStatus(AppointmentStatus.CONFIRMED);
        appointment.setConfirmedAt(LocalDateTime.now(BUSINESS_ZONE));
        return saveWithHistory(appointment, oldStatus, "CONFIRMED", "Appointment confirmed");
    }

    @Override
    @Transactional
    public AppointmentResponse checkIn(Long id) {
        Appointment appointment = findActive(id);
        AppointmentStatus oldStatus = appointment.getStatus();
        transitionService.validate(oldStatus, AppointmentStatus.CHECKED_IN);
        appointment.setStatus(AppointmentStatus.CHECKED_IN);
        appointment.setCheckedInAt(LocalDateTime.now(BUSINESS_ZONE));
        return saveWithHistory(appointment, oldStatus, "CHECKED_IN", "Patient checked in");
    }

    @Override
    @Transactional
    public AppointmentResponse start(Long id) {
        Appointment appointment = findActive(id);
        AppointmentStatus oldStatus = appointment.getStatus();
        transitionService.validate(oldStatus, AppointmentStatus.IN_PROGRESS);
        appointment.setStatus(AppointmentStatus.IN_PROGRESS);
        return saveWithHistory(appointment, oldStatus, "STARTED", "Appointment examination started");
    }

    @Override
    @Transactional
    public AppointmentResponse complete(Long id) {
        Appointment appointment = findActive(id);
        AppointmentStatus oldStatus = appointment.getStatus();
        transitionService.validate(oldStatus, AppointmentStatus.COMPLETED);
        appointment.setStatus(AppointmentStatus.COMPLETED);
        appointment.setCompletedAt(LocalDateTime.now(BUSINESS_ZONE));
        return saveWithHistory(appointment, oldStatus, "COMPLETED", "Appointment completed");
    }

    @Override
    @Transactional
    public AppointmentResponse cancel(Long id, CancelAppointmentRequest request) {
        Appointment appointment = findActive(id);
        AppointmentStatus oldStatus = appointment.getStatus();
        transitionService.validate(oldStatus, AppointmentStatus.CANCELLED);
        appointment.setStatus(AppointmentStatus.CANCELLED);
        appointment.setCancellationReason(request.reason());
        appointment.setCancelledAt(LocalDateTime.now(BUSINESS_ZONE));
        return saveWithHistory(appointment, oldStatus, "CANCELLED", "Cancelled by " +
                (request.cancelledBy() == null || request.cancelledBy().isBlank() ? "system" : request.cancelledBy()) +
                ": " + request.reason());
    }

    @Override
    @Transactional
    public AppointmentResponse reject(Long id, RejectAppointmentRequest request) {
        Appointment appointment = findActive(id);
        AppointmentStatus oldStatus = appointment.getStatus();
        transitionService.validate(oldStatus, AppointmentStatus.REJECTED);
        appointment.setStatus(AppointmentStatus.REJECTED);
        appointment.setCancellationReason(request.reason());
        return saveWithHistory(appointment, oldStatus, "REJECTED", "Appointment rejected: " + request.reason());
    }

    @Override
    @Transactional
    public AppointmentResponse reschedule(Long id, RescheduleAppointmentRequest request) {
        Appointment appointment = findActive(id);
        if (appointment.getStatus() == AppointmentStatus.COMPLETED ||
                appointment.getStatus() == AppointmentStatus.CANCELLED ||
                appointment.getStatus() == AppointmentStatus.NO_SHOW ||
                appointment.getStatus() == AppointmentStatus.REJECTED) {
            throw new BusinessException("Appointment cannot be rescheduled in its current status");
        }
        if (!request.newStartTime().isBefore(request.newEndTime())) {
            throw new BusinessException("newStartTime must be before newEndTime");
        }

        LocalDateTime newStart = LocalDateTime.of(request.newAppointmentDate(), request.newStartTime());
        LocalDateTime newEnd = LocalDateTime.of(request.newAppointmentDate(), request.newEndTime());
        if (newStart.isBefore(LocalDateTime.now(BUSINESS_ZONE))) {
            throw new BusinessException("Rescheduled appointment cannot be in the past");
        }
        int duration = request.durationMinutes() != null
                ? request.durationMinutes()
                : (int) Duration.between(request.newStartTime(), request.newEndTime()).toMinutes();
        if (duration <= 0 || duration != Duration.between(request.newStartTime(), request.newEndTime()).toMinutes()) {
            throw new BusinessException("durationMinutes must match the rescheduled time range");
        }

        DoctorAvailabilityResponse availability =
                doctorServiceClient.getAvailability(appointment.getDoctorId(), newStart, newEnd);
        if (availability == null || Boolean.FALSE.equals(availability.available())) {
            throw new BusinessException("Doctor is not available for the rescheduled time");
        }

        bookingLockRepository
                .findByDoctorIdAndAppointmentDate(appointment.getDoctorId(), request.newAppointmentDate())
                .orElseGet(() -> bookingLockRepository.saveAndFlush(
                        new AppointmentBookingLock(appointment.getDoctorId(), request.newAppointmentDate())));

        List<AppointmentStatus> occupying = List.of(
                AppointmentStatus.PENDING,
                AppointmentStatus.CONFIRMED,
                AppointmentStatus.CHECKED_IN,
                AppointmentStatus.IN_PROGRESS
        );
        if (appointmentRepository.existsByDoctorIdAndIdNotAndStatusInAndDeletedAtIsNullAndStartDateTimeLessThanAndEndDateTimeGreaterThan(
                appointment.getDoctorId(), appointment.getId(), occupying, newEnd, newStart)) {
            throw new AppointmentConflictException("Doctor already has an appointment in the rescheduled time");
        }
        if (appointmentRepository.existsByPatientIdAndIdNotAndStatusInAndDeletedAtIsNullAndStartDateTimeLessThanAndEndDateTimeGreaterThan(
                appointment.getPatientId(), appointment.getId(), occupying, newEnd, newStart)) {
            throw new AppointmentConflictException("Patient already has an appointment in the rescheduled time");
        }

        LocalDate oldDate = appointment.getAppointmentDate();
        LocalTime oldStart = appointment.getStartTime();
        LocalTime oldEnd = appointment.getEndTime();
        appointment.setAppointmentDate(request.newAppointmentDate());
        appointment.setStartTime(request.newStartTime());
        appointment.setEndTime(request.newEndTime());
        appointment.setStartDateTime(newStart);
        appointment.setEndDateTime(newEnd);
        appointment.setDurationMinutes(duration);
        Appointment saved = appointmentRepository.save(appointment);

        AppointmentHistory history = new AppointmentHistory();
        history.setAppointment(saved);
        history.setAction("RESCHEDULED");
        history.setOldStatus(saved.getStatus());
        history.setNewStatus(saved.getStatus());
        history.setOldAppointmentDate(oldDate);
        history.setOldStartTime(oldStart);
        history.setOldEndTime(oldEnd);
        history.setNewAppointmentDate(saved.getAppointmentDate());
        history.setNewStartTime(saved.getStartTime());
        history.setNewEndTime(saved.getEndTime());
        history.setDescription(request.reason());
        historyRepository.save(history);
        return mapper.toResponse(saved);
    }

    @Override
    @Transactional
    public AppointmentResponse noShow(Long id) {
        Appointment appointment = findActive(id);
        AppointmentStatus oldStatus = appointment.getStatus();
        transitionService.validate(oldStatus, AppointmentStatus.NO_SHOW);
        LocalDateTime appointmentStart = LocalDateTime.of(appointment.getAppointmentDate(), appointment.getStartTime());
        if (appointmentStart.isAfter(LocalDateTime.now(BUSINESS_ZONE).minusMinutes(30))) {
            throw new BusinessException("No-show can only be marked after the grace period");
        }
        if (appointment.getCheckedInAt() != null) {
            throw new BusinessException("No-show cannot be marked after check-in");
        }
        appointment.setStatus(AppointmentStatus.NO_SHOW);
        appointment.setNoShowAt(LocalDateTime.now(BUSINESS_ZONE));
        return saveWithHistory(appointment, oldStatus, "NO_SHOW", "Patient marked as no-show");
    }

    @Override
    @Transactional(readOnly = true)
    public List<AppointmentHistoryResponse> history(Long id) {
        findActive(id);
        return historyRepository.findByAppointmentIdOrderByCreatedAtAscIdAsc(id).stream()
                .map(history -> new AppointmentHistoryResponse(
                        history.getId(),
                        history.getAction(),
                        history.getOldStatus(),
                        history.getNewStatus(),
                        history.getOldAppointmentDate(),
                        history.getOldStartTime(),
                        history.getOldEndTime(),
                        history.getNewAppointmentDate(),
                        history.getNewStartTime(),
                        history.getNewEndTime(),
                        history.getChangedBy(),
                        history.getDescription(),
                        history.getCreatedAt()
                ))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AppointmentStatusResponse status(Long id) {
        Appointment appointment = findActive(id);
        return new AppointmentStatusResponse(
                appointment.getId(),
                appointment.getAppointmentCode(),
                appointment.getStatus(),
                appointment.getConfirmedAt(),
                appointment.getCheckedInAt(),
                appointment.getCompletedAt(),
                appointment.getCancelledAt(),
                appointment.getNoShowAt(),
                appointment.getUpdatedAt()
        );
    }

    private AppointmentResponse saveWithHistory(Appointment appointment, AppointmentStatus oldStatus,
                                                String action, String description) {
        Appointment saved = appointmentRepository.save(appointment);
        AppointmentHistory history = new AppointmentHistory();
        history.setAppointment(saved);
        history.setAction(action);
        history.setOldStatus(oldStatus);
        history.setNewStatus(saved.getStatus());
        history.setDescription(description);
        historyRepository.save(history);
        return mapper.toResponse(saved);
    }

    private Appointment findActive(Long id) {
        Appointment appointment = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
        if (appointment.getDeletedAt() != null) {
            throw new ResourceNotFoundException("Appointment not found");
        }
        return appointment;
    }

    private String hashRequest(CreateAppointmentRequest request) {
        String payload = String.join("|",
                String.valueOf(request.patientId()),
                String.valueOf(request.doctorId()),
                String.valueOf(request.appointmentDate()),
                String.valueOf(request.startTime()),
                String.valueOf(request.endTime()),
                String.valueOf(request.durationMinutes()),
                String.valueOf(request.appointmentType()),
                String.valueOf(request.reasonForVisit()),
                String.valueOf(request.symptoms()),
                String.valueOf(request.notes())
        );
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(payload.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to hash idempotency request");
        }
    }

    private PageResponse<AppointmentResponse> toPage(Page<Appointment> page, Pageable pageable) {
        return new PageResponse<>(
                page.getContent().stream().map(mapper::toResponse).toList(),
                pageable.getPageNumber(),
                pageable.getPageSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst(),
                page.isLast()
        );
    }
}
