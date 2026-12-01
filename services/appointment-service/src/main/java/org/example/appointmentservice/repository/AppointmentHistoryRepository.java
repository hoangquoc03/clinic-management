package org.example.appointmentservice.repository;

import org.example.appointmentservice.entity.AppointmentHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AppointmentHistoryRepository extends JpaRepository<AppointmentHistory, Long> {
    List<AppointmentHistory> findByAppointmentIdOrderByCreatedAtAscIdAsc(Long appointmentId);
}
