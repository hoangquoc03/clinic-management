package org.example.appointmentservice.service;

import org.example.appointmentservice.dto.request.CreateAppointmentRequest;
import org.example.appointmentservice.dto.request.UpdateAppointmentRequest;
import org.example.appointmentservice.dto.request.CancelAppointmentRequest;
import org.example.appointmentservice.dto.request.RejectAppointmentRequest;
import org.example.appointmentservice.dto.request.RescheduleAppointmentRequest;
import org.example.appointmentservice.dto.response.AppointmentResponse;
import org.example.appointmentservice.dto.response.AppointmentHistoryResponse;
import org.example.appointmentservice.dto.response.AppointmentStatusResponse;
import org.example.appointmentservice.dto.response.PageResponse;
import org.example.appointmentservice.enums.AppointmentStatus;
import org.example.appointmentservice.enums.AppointmentType;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.time.LocalDateTime;

public interface AppointmentService {
    AppointmentResponse create(CreateAppointmentRequest request, String idempotencyKey);
    PageResponse<AppointmentResponse> search(Long patientId, Long doctorId, AppointmentStatus status,
                                             AppointmentType appointmentType, LocalDate appointmentDate,
                                             LocalDate startDate, LocalDate endDate, String keyword,
                                             LocalDateTime createdFrom, LocalDateTime createdTo, Pageable pageable);
    PageResponse<AppointmentResponse> findByPatient(Long patientId, AppointmentStatus status,
                                                    LocalDate startDate, LocalDate endDate, Pageable pageable);
    PageResponse<AppointmentResponse> findByDoctor(Long doctorId, AppointmentStatus status,
                                                   LocalDate startDate, LocalDate endDate, Pageable pageable);
    PageResponse<AppointmentResponse> findByDate(LocalDate date, Pageable pageable);
    AppointmentResponse findById(Long id);
    AppointmentResponse findByCode(String appointmentCode);
    AppointmentResponse update(Long id, UpdateAppointmentRequest request);
    void softDelete(Long id);
    AppointmentResponse confirm(Long id);
    AppointmentResponse checkIn(Long id);
    AppointmentResponse start(Long id);
    AppointmentResponse complete(Long id);
    AppointmentResponse cancel(Long id, CancelAppointmentRequest request);
    AppointmentResponse reject(Long id, RejectAppointmentRequest request);
    AppointmentResponse noShow(Long id);
    AppointmentResponse reschedule(Long id, RescheduleAppointmentRequest request);
    java.util.List<AppointmentHistoryResponse> history(Long id);
    AppointmentStatusResponse status(Long id);
}
