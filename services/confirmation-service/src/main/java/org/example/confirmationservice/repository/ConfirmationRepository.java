package org.example.confirmationservice.repository;

import org.example.confirmationservice.domain.entity.Confirmation;
import org.example.confirmationservice.domain.enums.ConfirmationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ConfirmationRepository extends JpaRepository<Confirmation, Long>,
        JpaSpecificationExecutor<Confirmation> {
    Optional<Confirmation> findByConfirmationCode(String confirmationCode);
    List<Confirmation> findByAppointmentIdOrderByCreatedAtDesc(Long appointmentId);
    boolean existsByAppointmentIdAndStatusIn(Long appointmentId, List<ConfirmationStatus> statuses);
    List<Confirmation> findByStatusInAndExpiresAtBefore(List<ConfirmationStatus> statuses, LocalDateTime time);
}
