package org.example.confirmationservice.repository;

import org.example.confirmationservice.domain.entity.ConfirmationHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ConfirmationHistoryRepository extends JpaRepository<ConfirmationHistory, Long> {
    List<ConfirmationHistory> findByConfirmationIdOrderByCreatedAtAsc(Long confirmationId);
}
