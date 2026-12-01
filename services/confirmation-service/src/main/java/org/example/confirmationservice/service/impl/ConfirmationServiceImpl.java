package org.example.confirmationservice.service.impl;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.example.confirmationservice.domain.entity.Confirmation;
import org.example.confirmationservice.domain.entity.ConfirmationHistory;
import org.example.confirmationservice.domain.enums.ConfirmationStatus;
import org.example.confirmationservice.domain.enums.DeliveryStatus;
import org.example.confirmationservice.domain.enums.HistoryAction;
import org.example.confirmationservice.domain.enums.NotificationChannel;
import org.example.confirmationservice.dto.request.ConfirmationCancelRequest;
import org.example.confirmationservice.dto.request.ConfirmationConfirmRequest;
import org.example.confirmationservice.dto.request.ConfirmationCreateRequest;
import org.example.confirmationservice.dto.request.ConfirmationRejectRequest;
import org.example.confirmationservice.dto.request.ConfirmationResendRequest;
import org.example.confirmationservice.dto.request.ConfirmationSearchRequest;
import org.example.confirmationservice.dto.response.ConfirmationDetailResponse;
import org.example.confirmationservice.dto.response.ConfirmationHistoryResponse;
import org.example.confirmationservice.dto.response.ConfirmationResponse;
import org.example.confirmationservice.dto.response.ConfirmationStatusResponse;
import org.example.confirmationservice.dto.response.PagedResponse;
import org.example.confirmationservice.exception.ConfirmationExpiredException;
import org.example.confirmationservice.exception.DuplicateResourceException;
import org.example.confirmationservice.exception.InvalidConfirmationStateException;
import org.example.confirmationservice.exception.InvalidConfirmationTokenException;
import org.example.confirmationservice.exception.InvalidRequestException;
import org.example.confirmationservice.exception.ResourceNotFoundException;
import org.example.confirmationservice.integration.appointment.AppointmentClient;
import org.example.confirmationservice.integration.appointment.AppointmentDetails;
import org.example.confirmationservice.integration.patient.PatientClient;
import org.example.confirmationservice.integration.patient.PatientDetails;
import org.example.confirmationservice.mapper.ConfirmationMapper;
import org.example.confirmationservice.notification.provider.NotificationResult;
import org.example.confirmationservice.notification.service.NotificationService;
import org.example.confirmationservice.repository.ConfirmationHistoryRepository;
import org.example.confirmationservice.repository.ConfirmationRepository;
import org.example.confirmationservice.service.ConfirmationService;
import org.example.confirmationservice.specification.ConfirmationSpecifications;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConfirmationServiceImpl implements ConfirmationService {
    private static final Set<ConfirmationStatus> ACTIVE = Set.of(ConfirmationStatus.PENDING, ConfirmationStatus.SENT);
    private static final Set<ConfirmationStatus> TERMINAL = Set.of(ConfirmationStatus.CONFIRMED,
            ConfirmationStatus.REJECTED,
            ConfirmationStatus.EXPIRED, ConfirmationStatus.CANCELLED,
            ConfirmationStatus.FAILED);
    private static final Map<String, String> SORT_FIELDS = Map.of(
            "id", "id",
            "createdAt", "createdAt",
            "expiresAt", "expiresAt",
            "status", "status",
            "deliveryStatus", "deliveryStatus",
            "appointmentId", "appointmentId",
            "patientId", "patientId");

    private final ConfirmationRepository confirmations;
    private final ConfirmationHistoryRepository historyRepository;
    private final ConfirmationMapper mapper;
    private final AppointmentClient appointmentClient;
    private final PatientClient patientClient;
    private final NotificationService notificationService;
    private final SecureRandom secureRandom = new SecureRandom();
    private final int maxRetryCount;

    public ConfirmationServiceImpl(
            ConfirmationRepository confirmations,
            ConfirmationHistoryRepository historyRepository,
            ConfirmationMapper mapper,
            AppointmentClient appointmentClient,
            PatientClient patientClient,
            NotificationService notificationService,
            @Value("${confirmation.retry.max-count:3}") int maxRetryCount) {
        this.confirmations = confirmations;
        this.historyRepository = historyRepository;
        this.mapper = mapper;
        this.appointmentClient = appointmentClient;
        this.patientClient = patientClient;
        this.notificationService = notificationService;
        this.maxRetryCount = maxRetryCount;
    }

    @Override
    @Transactional
    public ConfirmationDetailResponse create(ConfirmationCreateRequest request) {
        AppointmentDetails appointment = appointmentClient.getAppointment(request.appointmentId());
        if (appointment == null || !request.appointmentId().equals(appointment.id())) {
            throw new InvalidRequestException("Appointment response does not match the requested appointment");
        }
        if (Boolean.TRUE.equals(appointment.cancelled())
                || "CANCELLED".equalsIgnoreCase(appointment.status())
                || "CANCELED".equalsIgnoreCase(appointment.status())) {
            throw new InvalidConfirmationStateException("Cannot create confirmation for a cancelled appointment");
        }

        if (confirmations.existsByAppointmentIdAndStatusIn(request.appointmentId(), List.copyOf(ACTIVE))) {
            throw new DuplicateResourceException("An active confirmation already exists for this appointment");
        }

        PatientDetails patient = patientClient.getPatient(appointment.patientId());
        if (patient == null) {
            throw new InvalidRequestException("Patient data could not be obtained for the appointment");
        }
        if (!"ACTIVE".equalsIgnoreCase(patient.status())) {
            throw new InvalidRequestException("Patient is not eligible for confirmation");
        }
        if (request.channel() == NotificationChannel.EMAIL
                && (patient.email() == null || patient.email().isBlank())) {
            throw new InvalidRequestException("Patient email is required for EMAIL confirmation");
        }
        if (request.channel() == NotificationChannel.SMS
                && (patient.phoneNumber() == null || patient.phoneNumber().isBlank())) {
            throw new InvalidRequestException("Patient phone number is required for SMS confirmation");
        }

        String token = createToken();
        Confirmation confirmation = new Confirmation();
        confirmation.setConfirmationCode(createCode());
        confirmation.setAppointmentId(request.appointmentId());
        confirmation.setPatientId(patient.id());
        confirmation.setPatientName(patient.fullName());
        confirmation.setPatientEmail(patient.email());
        confirmation.setPatientPhone(patient.phoneNumber());
        confirmation.setChannel(request.channel());
        confirmation.setStatus(ConfirmationStatus.PENDING);
        confirmation.setDeliveryStatus(DeliveryStatus.PENDING);
        confirmation.setConfirmationTokenHash(hash(token));
        confirmation.setExpiresAt(request.expiresAt());
        confirmation.setRetryCount(0);

        confirmation = confirmations.save(confirmation);
        addHistory(confirmation, HistoryAction.CREATED, null,
                ConfirmationStatus.PENDING.name(), "Confirmation request created");

        sendNotification(confirmation, request.channel(), patient, token, false);
        return mapper.toDetail(confirmations.saveAndFlush(confirmation));
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<ConfirmationResponse> search(ConfirmationSearchRequest request) {
        int page = request.page() == null ? 0 : request.page();
        int size = request.size() == null ? 10 : request.size();
        String sortField = request.sortBy() == null
                ? "createdAt"
                : SORT_FIELDS.getOrDefault(request.sortBy(), "createdAt");
        Sort.Direction direction = "DESC".equalsIgnoreCase(request.sortDirection())
                ? Sort.Direction.DESC
                : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortField));
        Page<Confirmation> result = confirmations.findAll(
                ConfirmationSpecifications.from(request), pageable);
        return PagedResponse.from(result.map(mapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public ConfirmationDetailResponse getById(Long id) {
        return mapper.toDetail(findById(id));
    }

    @Override
    @Transactional(readOnly = true)
    public ConfirmationDetailResponse getByCode(String confirmationCode) {
        Confirmation confirmation = confirmations.findByConfirmationCode(confirmationCode)
                .orElseThrow(() -> new ResourceNotFoundException("Confirmation was not found"));
        return mapper.toDetail(confirmation);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ConfirmationResponse> getByAppointmentId(Long appointmentId) {
        return confirmations.findByAppointmentIdOrderByCreatedAtDesc(appointmentId).stream()
                .map(mapper::toResponse).toList();
    }

    @Override
    @Transactional
    public ConfirmationDetailResponse confirm(Long id, ConfirmationConfirmRequest request) {
        Confirmation confirmation = findById(id);
        validateActiveAndToken(confirmation, request.confirmationToken());
        AppointmentDetails appointment = appointmentClient.getAppointment(confirmation.getAppointmentId());
        if (appointment == null || Boolean.TRUE.equals(appointment.cancelled())
                || "CANCELLED".equalsIgnoreCase(appointment.status())
                || "CANCELED".equalsIgnoreCase(appointment.status())) {
            throw new InvalidConfirmationStateException("The appointment has been cancelled");
        }
        if (confirmation.getStatus() == ConfirmationStatus.CONFIRMED) {
            return mapper.toDetail(confirmation);
        }
        String oldStatus = confirmation.getStatus().name();
        confirmation.setStatus(ConfirmationStatus.CONFIRMED);
        confirmation.setConfirmedAt(LocalDateTime.now());
        addHistory(confirmation, HistoryAction.CONFIRMED, oldStatus,
                ConfirmationStatus.CONFIRMED.name(), "Patient confirmed the appointment");
        return mapper.toDetail(confirmations.save(confirmation));
    }

    @Override
    @Transactional
    public ConfirmationDetailResponse reject(Long id, ConfirmationRejectRequest request) {
        Confirmation confirmation = findById(id);
        if (TERMINAL.contains(confirmation.getStatus())) {
            throw new InvalidConfirmationStateException("This confirmation cannot be rejected");
        }
        validateActiveAndToken(confirmation, request.confirmationToken());
        String oldStatus = confirmation.getStatus().name();
        confirmation.setStatus(ConfirmationStatus.REJECTED);
        confirmation.setRejectedAt(LocalDateTime.now());
        addHistory(confirmation, HistoryAction.REJECTED, oldStatus,
                ConfirmationStatus.REJECTED.name(),
                request.reason() == null ? "Patient rejected the appointment" : "Patient rejected the appointment");
        return mapper.toDetail(confirmations.save(confirmation));
    }

    @Override
    @Transactional
    public ConfirmationDetailResponse resend(Long id, ConfirmationResendRequest request) {
        Confirmation confirmation = findById(id);
        if (TERMINAL.contains(confirmation.getStatus())) {
            throw new InvalidConfirmationStateException("A notification cannot be resent after the confirmation ends");
        }
        if (confirmation.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new ConfirmationExpiredException("The confirmation request has expired");
        }
        if (confirmation.getRetryCount() >= maxRetryCount) {
            throw new InvalidConfirmationStateException("Maximum notification retry count has been reached");
        }
        if (request.channel() == NotificationChannel.EMAIL
                && (confirmation.getPatientEmail() == null || confirmation.getPatientEmail().isBlank())) {
            throw new InvalidRequestException("Patient email is required for EMAIL confirmation");
        }
        if (request.channel() == NotificationChannel.SMS
                && (confirmation.getPatientPhone() == null || confirmation.getPatientPhone().isBlank())) {
            throw new InvalidRequestException("Patient phone number is required for SMS confirmation");
        }
        confirmation.setChannel(request.channel());
        confirmation.setRetryCount(confirmation.getRetryCount() + 1);
        confirmation.setDeliveryStatus(DeliveryStatus.PENDING);
        String resendToken = createToken();
        confirmation.setConfirmationTokenHash(hash(resendToken));
        sendNotification(confirmation, request.channel(), null, resendToken, true);
        return mapper.toDetail(confirmations.save(confirmation));
    }

    @Override
    @Transactional
    public ConfirmationDetailResponse cancel(Long id, ConfirmationCancelRequest request) {
        Confirmation confirmation = findById(id);
        if (TERMINAL.contains(confirmation.getStatus())) {
            throw new InvalidConfirmationStateException("This confirmation cannot be cancelled");
        }
        String oldStatus = confirmation.getStatus().name();
        confirmation.setStatus(ConfirmationStatus.CANCELLED);
        confirmation.setCancelledAt(LocalDateTime.now());
        confirmation.setDeliveryStatus(DeliveryStatus.NOT_SENT);
        addHistory(confirmation, HistoryAction.CANCELLED, oldStatus,
                ConfirmationStatus.CANCELLED.name(),
                request.reason() == null ? "Confirmation cancelled" : "Confirmation cancelled");
        return mapper.toDetail(confirmations.save(confirmation));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ConfirmationHistoryResponse> getHistory(Long id) {
        findById(id);
        return historyRepository.findByConfirmationIdOrderByCreatedAtAsc(id).stream()
                .map(mapper::toHistory).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ConfirmationStatusResponse getStatus(Long id) {
        return mapper.toStatus(findById(id));
    }

    @Override
    @Transactional
    public int expireOverdue() {
        LocalDateTime now = LocalDateTime.now();
        List<Confirmation> overdue = confirmations.findByStatusInAndExpiresAtBefore(
                List.copyOf(ACTIVE), now);
        for (Confirmation confirmation : overdue) {
            String oldStatus = confirmation.getStatus().name();
            confirmation.setStatus(ConfirmationStatus.EXPIRED);
            addHistory(confirmation, HistoryAction.EXPIRED, oldStatus,
                    ConfirmationStatus.EXPIRED.name(), "Confirmation request expired");
        }
        confirmations.saveAll(overdue);
        return overdue.size();
    }

    private void sendNotification(Confirmation confirmation, NotificationChannel channel,
            PatientDetails patient, String confirmationToken, boolean retried) {
        String recipient = channel == NotificationChannel.EMAIL
                ? (patient == null ? confirmation.getPatientEmail() : patient.email())
                : (patient == null ? confirmation.getPatientPhone() : patient.phoneNumber());
        NotificationResult result = notificationService.send(
                channel, recipient, confirmation.getConfirmationCode(), confirmationToken);
        if (retried) {
            addHistory(confirmation, HistoryAction.NOTIFICATION_RETRIED,
                    confirmation.getStatus().name(), confirmation.getStatus().name(),
                    "Confirmation notification resent by mock provider");
        }
        if (result.deliveryStatus() == DeliveryStatus.SENT
                || result.deliveryStatus() == DeliveryStatus.DELIVERED) {
            confirmation.setDeliveryStatus(DeliveryStatus.SENT);
            confirmation.setSentAt(LocalDateTime.now());
            confirmation.setStatus(ConfirmationStatus.SENT);
            confirmation.setLastError(null);
            addHistory(confirmation, HistoryAction.NOTIFICATION_SENT,
                    ConfirmationStatus.PENDING.name(), ConfirmationStatus.SENT.name(),
                    "Mock notification provider accepted the request");
        } else {
            confirmation.setDeliveryStatus(DeliveryStatus.FAILED);
            confirmation.setStatus(ConfirmationStatus.FAILED);
            confirmation.setLastError(result.error());
            addHistory(confirmation, HistoryAction.NOTIFICATION_FAILED,
                    ConfirmationStatus.PENDING.name(), ConfirmationStatus.FAILED.name(),
                    "Notification provider failed to accept the request");
        }
    }

    private void validateActiveAndToken(Confirmation confirmation, String token) {
        if (!ACTIVE.contains(confirmation.getStatus())
                && confirmation.getStatus() != ConfirmationStatus.CONFIRMED) {
            throw new InvalidConfirmationStateException("Confirmation is not in an active state");
        }
        if (confirmation.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new ConfirmationExpiredException("The confirmation request has expired");
        }
        if (!MessageDigest.isEqual(
                hash(token).getBytes(StandardCharsets.UTF_8),
                confirmation.getConfirmationTokenHash().getBytes(StandardCharsets.UTF_8))) {
            throw new InvalidConfirmationTokenException("Confirmation token is invalid");
        }
    }

    private Confirmation findById(Long id) {
        return confirmations.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Confirmation was not found"));
    }

    private void addHistory(Confirmation confirmation, HistoryAction action,
            String oldStatus, String newStatus, String description) {
        ConfirmationHistory history = new ConfirmationHistory();
        history.setConfirmationId(confirmation.getId());
        history.setAction(action);
        history.setOldStatus(oldStatus);
        history.setNewStatus(newStatus);
        history.setDescription(description);
        historyRepository.save(history);
    }

    private String createToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String createCode() {
        String date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        byte[] bytes = new byte[4];
        secureRandom.nextBytes(bytes);
        String random = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(bytes).replace("-", "").replace("_", "");
        return "CONF-" + date + "-" + random.substring(0, 6).toUpperCase(Locale.ROOT);
    }

    private String hash(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return Base64.getEncoder().encodeToString(
                    digest.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to secure confirmation token");
        }
    }
}
