package org.example.confirmationservice.mapper;

import org.example.confirmationservice.domain.entity.Confirmation;
import org.example.confirmationservice.domain.entity.ConfirmationHistory;
import org.example.confirmationservice.dto.response.ConfirmationDetailResponse;
import org.example.confirmationservice.dto.response.ConfirmationHistoryResponse;
import org.example.confirmationservice.dto.response.ConfirmationResponse;
import org.example.confirmationservice.dto.response.ConfirmationStatusResponse;
import org.springframework.stereotype.Component;

@Component
public class ConfirmationMapper {
    public ConfirmationResponse toResponse(Confirmation confirmation) {
        return new ConfirmationResponse(
                confirmation.getId(), confirmation.getConfirmationCode(), confirmation.getAppointmentId(),
                confirmation.getPatientId(), confirmation.getPatientName(), confirmation.getChannel(),
                confirmation.getStatus(), confirmation.getDeliveryStatus(), confirmation.getExpiresAt(),
                confirmation.getSentAt(), confirmation.getCreatedAt());
    }

    public ConfirmationDetailResponse toDetail(Confirmation confirmation) {
        return new ConfirmationDetailResponse(
                confirmation.getId(), confirmation.getConfirmationCode(), confirmation.getAppointmentId(),
                confirmation.getPatientId(), confirmation.getPatientName(), confirmation.getPatientEmail(),
                confirmation.getPatientPhone(), confirmation.getChannel(), confirmation.getStatus(),
                confirmation.getDeliveryStatus(), confirmation.getExpiresAt(), confirmation.getSentAt(),
                confirmation.getConfirmedAt(), confirmation.getRejectedAt(), confirmation.getCancelledAt(),
                confirmation.getRetryCount(), confirmation.getCreatedAt(), confirmation.getUpdatedAt());
    }

    public ConfirmationStatusResponse toStatus(Confirmation confirmation) {
        return new ConfirmationStatusResponse(
                confirmation.getId(), confirmation.getAppointmentId(), confirmation.getStatus(),
                confirmation.getDeliveryStatus(), confirmation.getConfirmedAt());
    }

    public ConfirmationHistoryResponse toHistory(ConfirmationHistory history) {
        return new ConfirmationHistoryResponse(
                history.getId(), history.getConfirmationId(), history.getAction(),
                history.getOldStatus(), history.getNewStatus(), history.getDescription(),
                history.getCreatedAt());
    }
}
