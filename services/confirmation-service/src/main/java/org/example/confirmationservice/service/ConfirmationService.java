package org.example.confirmationservice.service;

import org.example.confirmationservice.dto.request.ConfirmationCancelRequest;
import org.example.confirmationservice.dto.request.ConfirmationConfirmRequest;
import org.example.confirmationservice.dto.request.ConfirmationCreateRequest;
import org.example.confirmationservice.dto.request.ConfirmationRejectRequest;
import org.example.confirmationservice.dto.request.ConfirmationResendRequest;
import org.example.confirmationservice.dto.request.ConfirmationSearchRequest;
import org.example.confirmationservice.dto.response.ConfirmationDetailResponse;
import org.example.confirmationservice.dto.response.ConfirmationHistoryResponse;
import org.example.confirmationservice.dto.response.ConfirmationResponse;
import org.example.confirmationservice.dto.response.ConfirmationStatusResponse;
import org.example.confirmationservice.dto.response.PagedResponse;

import java.util.List;

public interface ConfirmationService {
    ConfirmationDetailResponse create(ConfirmationCreateRequest request);
    PagedResponse<ConfirmationResponse> search(ConfirmationSearchRequest request);
    ConfirmationDetailResponse getById(Long id);
    ConfirmationDetailResponse getByCode(String confirmationCode);
    List<ConfirmationResponse> getByAppointmentId(Long appointmentId);
    ConfirmationDetailResponse confirm(Long id, ConfirmationConfirmRequest request);
    ConfirmationDetailResponse reject(Long id, ConfirmationRejectRequest request);
    ConfirmationDetailResponse resend(Long id, ConfirmationResendRequest request);
    ConfirmationDetailResponse cancel(Long id, ConfirmationCancelRequest request);
    List<ConfirmationHistoryResponse> getHistory(Long id);
    ConfirmationStatusResponse getStatus(Long id);
    int expireOverdue();
}
