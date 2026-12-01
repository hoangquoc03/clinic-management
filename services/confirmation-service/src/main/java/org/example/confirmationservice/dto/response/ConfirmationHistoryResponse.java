package org.example.confirmationservice.dto.response;

import org.example.confirmationservice.domain.enums.HistoryAction;

import java.time.LocalDateTime;

public record ConfirmationHistoryResponse(
        Long id,
        Long confirmationId,
        HistoryAction action,
        String oldStatus,
        String newStatus,
        String description,
        LocalDateTime createdAt) {
}
