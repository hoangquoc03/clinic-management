package org.example.appointmentservice.repository;

import org.example.appointmentservice.entity.Appointment;
import org.example.appointmentservice.enums.AppointmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Optional;

public interface AppointmentRepository extends JpaRepository<Appointment, Long>, JpaSpecificationExecutor<Appointment> {
    Optional<Appointment> findByAppointmentCodeAndDeletedAtIsNull(String appointmentCode);

    boolean existsByPatientIdAndStatusInAndDeletedAtIsNullAndStartDateTimeLessThanAndEndDateTimeGreaterThan(
            Long patientId,
            Collection<AppointmentStatus> statuses,
            LocalDateTime endDateTime,
            LocalDateTime startDateTime
    );

    boolean existsByDoctorIdAndStatusInAndDeletedAtIsNullAndStartDateTimeLessThanAndEndDateTimeGreaterThan(
            Long doctorId,
            Collection<AppointmentStatus> statuses,
            LocalDateTime endDateTime,
            LocalDateTime startDateTime
    );

    boolean existsByDoctorIdAndIdNotAndStatusInAndDeletedAtIsNullAndStartDateTimeLessThanAndEndDateTimeGreaterThan(
            Long doctorId,
            Long appointmentId,
            Collection<AppointmentStatus> statuses,
            LocalDateTime endDateTime,
            LocalDateTime startDateTime
    );

    boolean existsByPatientIdAndIdNotAndStatusInAndDeletedAtIsNullAndStartDateTimeLessThanAndEndDateTimeGreaterThan(
            Long patientId,
            Long appointmentId,
            Collection<AppointmentStatus> statuses,
            LocalDateTime endDateTime,
            LocalDateTime startDateTime
    );
}
