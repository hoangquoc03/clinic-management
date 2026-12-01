package org.example.confirmationservice.service;

import org.example.confirmationservice.domain.entity.Confirmation;
import org.example.confirmationservice.domain.enums.ConfirmationStatus;
import org.example.confirmationservice.domain.enums.DeliveryStatus;
import org.example.confirmationservice.domain.enums.NotificationChannel;
import org.example.confirmationservice.dto.request.ConfirmationConfirmRequest;
import org.example.confirmationservice.dto.request.ConfirmationCreateRequest;
import org.example.confirmationservice.dto.request.ConfirmationResendRequest;
import org.example.confirmationservice.exception.DuplicateResourceException;
import org.example.confirmationservice.exception.InvalidConfirmationStateException;
import org.example.confirmationservice.exception.InvalidRequestException;
import org.example.confirmationservice.integration.appointment.AppointmentClient;
import org.example.confirmationservice.integration.appointment.AppointmentDetails;
import org.example.confirmationservice.integration.patient.PatientClient;
import org.example.confirmationservice.integration.patient.PatientDetails;
import org.example.confirmationservice.mapper.ConfirmationMapper;
import org.example.confirmationservice.notification.service.NotificationService;
import org.example.confirmationservice.repository.ConfirmationHistoryRepository;
import org.example.confirmationservice.repository.ConfirmationRepository;
import org.example.confirmationservice.service.impl.ConfirmationServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConfirmationServiceImplTest {
    @Mock
    private ConfirmationRepository confirmationRepository;
    @Mock
    private ConfirmationHistoryRepository historyRepository;
    @Mock
    private AppointmentClient appointmentClient;
    @Mock
    private PatientClient patientClient;
    @Mock
    private NotificationService notificationService;

    private ConfirmationServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ConfirmationServiceImpl(
                confirmationRepository,
                historyRepository,
                new ConfirmationMapper(),
                appointmentClient,
                patientClient,
                notificationService,
                3);
    }

    @Test
    void rejectsDuplicateActiveConfirmation() {
        ConfirmationCreateRequest request = new ConfirmationCreateRequest(
                1001L, NotificationChannel.EMAIL, LocalDateTime.now().plusDays(1));
        when(appointmentClient.getAppointment(1001L))
                .thenReturn(new AppointmentDetails(1001L, 10L, "SCHEDULED", false));
        when(confirmationRepository.existsByAppointmentIdAndStatusIn(
                anyLong(), any())).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> service.create(request));
    }

    @Test
    void rejectsResendAboveRetryLimit() {
        Confirmation confirmation = confirmation();
        confirmation.setRetryCount(3);
        when(confirmationRepository.findById(1L)).thenReturn(java.util.Optional.of(confirmation));

        assertThrows(InvalidConfirmationStateException.class,
                () -> service.resend(1L,
                        new ConfirmationResendRequest(NotificationChannel.EMAIL)));
    }

    @Test
    void activePatientAllowsEmailConfirmationCreation() {
        ConfirmationCreateRequest request = new ConfirmationCreateRequest(
                1001L, NotificationChannel.EMAIL, LocalDateTime.now().plusDays(1));
        when(appointmentClient.getAppointment(1001L))
                .thenReturn(new AppointmentDetails(1001L, 10L, "PENDING", false));
        when(patientClient.getPatient(10L))
                .thenReturn(new PatientDetails(10L, "Test Patient",
                        "patient@example.test", "+10000000000", "ACTIVE"));
        when(confirmationRepository.save(any(Confirmation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(confirmationRepository.saveAndFlush(any(Confirmation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(notificationService.send(any(), any(), any(), any()))
                .thenReturn(new org.example.confirmationservice.notification.provider.NotificationResult(
                        DeliveryStatus.SENT, null));

        assertEquals(ConfirmationStatus.SENT, service.create(request).status());
    }

    @Test
    void rejectsAppointmentWithCancelledFlag() {
        ConfirmationCreateRequest request = new ConfirmationCreateRequest(
                1001L, NotificationChannel.EMAIL, LocalDateTime.now().plusDays(1));
        when(appointmentClient.getAppointment(1001L))
                .thenReturn(new AppointmentDetails(1001L, 10L, "PENDING", true));

        assertThrows(InvalidConfirmationStateException.class, () -> service.create(request));
    }

    @Test
    void rejectsAppointmentWithCancelledStatusWhenCancelledFlagIsMissing() {
        ConfirmationCreateRequest request = new ConfirmationCreateRequest(
                1001L, NotificationChannel.EMAIL, LocalDateTime.now().plusDays(1));
        when(appointmentClient.getAppointment(1001L))
                .thenReturn(new AppointmentDetails(1001L, 10L, "CANCELLED", null));

        assertThrows(InvalidConfirmationStateException.class, () -> service.create(request));
    }

    @Test
    void confirmsAppointmentWhenCancelledFlagIsMissingAndStatusIsActive()
            throws NoSuchAlgorithmException {
        Confirmation confirmation = confirmation();
        String token = "test-confirmation-token";
        confirmation.setConfirmationTokenHash(hashToken(token));
        when(confirmationRepository.findById(1L)).thenReturn(java.util.Optional.of(confirmation));
        when(appointmentClient.getAppointment(1001L))
                .thenReturn(new AppointmentDetails(1001L, 10L, "PENDING", null));
        when(confirmationRepository.save(any(Confirmation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        assertEquals(ConfirmationStatus.CONFIRMED,
                service.confirm(1L, new ConfirmationConfirmRequest(token)).status());
    }

    @Test
    void inactivePatientIsRejectedForEmailAndSms() {
        ConfirmationCreateRequest emailRequest = new ConfirmationCreateRequest(
                1001L, NotificationChannel.EMAIL, LocalDateTime.now().plusDays(1));
        ConfirmationCreateRequest smsRequest = new ConfirmationCreateRequest(
                1001L, NotificationChannel.SMS, LocalDateTime.now().plusDays(1));
        when(appointmentClient.getAppointment(1001L))
                .thenReturn(new AppointmentDetails(1001L, 10L, "PENDING", false));
        when(patientClient.getPatient(10L))
                .thenReturn(new PatientDetails(10L, "Test Patient",
                        "patient@example.test", "+10000000000", "INACTIVE"));

        assertThrows(InvalidRequestException.class, () -> service.create(emailRequest));
        assertThrows(InvalidRequestException.class, () -> service.create(smsRequest));
    }

    @Test
    void missingAndUnknownPatientStatusFailSafely() {
        ConfirmationCreateRequest request = new ConfirmationCreateRequest(
                1001L, NotificationChannel.EMAIL, LocalDateTime.now().plusDays(1));
        when(appointmentClient.getAppointment(1001L))
                .thenReturn(new AppointmentDetails(1001L, 10L, "PENDING", false));
        when(patientClient.getPatient(10L))
                .thenReturn(null, new PatientDetails(10L, "Test Patient",
                        "patient@example.test", "+10000000000", "UNKNOWN"));

        assertThrows(InvalidRequestException.class, () -> service.create(request));
        assertThrows(InvalidRequestException.class, () -> service.create(request));
    }

    @Test
    void expiresOverdueConfirmations() {
        Confirmation confirmation = confirmation();
        confirmation.setStatus(ConfirmationStatus.PENDING);
        confirmation.setExpiresAt(LocalDateTime.now().minusMinutes(1));
        when(confirmationRepository.findByStatusInAndExpiresAtBefore(
                any(), any())).thenReturn(List.of(confirmation));

        int expired = service.expireOverdue();

        assertEquals(1, expired);
        assertEquals(ConfirmationStatus.EXPIRED, confirmation.getStatus());
    }

    private Confirmation confirmation() {
        Confirmation confirmation = new Confirmation();
        confirmation.setId(1L);
        confirmation.setConfirmationCode("CONF-TEST");
        confirmation.setAppointmentId(1001L);
        confirmation.setPatientId(10L);
        confirmation.setPatientName("Test Patient");
        confirmation.setPatientEmail("patient@example.test");
        confirmation.setPatientPhone("+10000000000");
        confirmation.setChannel(NotificationChannel.EMAIL);
        confirmation.setStatus(ConfirmationStatus.PENDING);
        confirmation.setDeliveryStatus(DeliveryStatus.NOT_SENT);
        confirmation.setConfirmationTokenHash("unused");
        confirmation.setExpiresAt(LocalDateTime.now().plusHours(1));
        confirmation.setRetryCount(0);
        return confirmation;
    }

    private String hashToken(String token) throws NoSuchAlgorithmException {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        return Base64.getEncoder().encodeToString(
                digest.digest(token.getBytes(StandardCharsets.UTF_8)));
    }
}
