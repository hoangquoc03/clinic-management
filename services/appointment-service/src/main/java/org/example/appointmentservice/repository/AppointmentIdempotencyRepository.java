package org.example.appointmentservice.repository;

import org.example.appointmentservice.entity.AppointmentIdempotencyRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AppointmentIdempotencyRepository extends JpaRepository<AppointmentIdempotencyRecord, Long> {
    Optional<AppointmentIdempotencyRecord> findByIdempotencyKey(String idempotencyKey);
}
