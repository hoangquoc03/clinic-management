package org.example.appointmentservice.repository;

import jakarta.persistence.LockModeType;
import org.example.appointmentservice.entity.AppointmentBookingLock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.time.LocalDate;
import java.util.Optional;

public interface AppointmentBookingLockRepository extends JpaRepository<AppointmentBookingLock, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<AppointmentBookingLock> findByDoctorIdAndAppointmentDate(Long doctorId, LocalDate appointmentDate);
}
