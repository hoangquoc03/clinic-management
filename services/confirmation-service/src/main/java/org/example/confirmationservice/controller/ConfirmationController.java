package org.example.confirmationservice.controller;

import jakarta.validation.Valid;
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
import org.example.confirmationservice.service.ConfirmationService;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@Validated
@RestController
@RequestMapping("/api/v1/confirmations")
public class ConfirmationController {
    private final ConfirmationService confirmationService;

    public ConfirmationController(ConfirmationService confirmationService) {
        this.confirmationService = confirmationService;
    }

    @PostMapping
    public ResponseEntity<ConfirmationDetailResponse> create(
            @Valid @RequestBody ConfirmationCreateRequest request) {
        ConfirmationDetailResponse created = confirmationService.create(request);
        return ResponseEntity.created(URI.create("/api/v1/confirmations/" + created.id()))
                .body(created);
    }

    @GetMapping
    public PagedResponse<ConfirmationResponse> search(
            @Valid @ModelAttribute ConfirmationSearchRequest request) {
        return confirmationService.search(request);
    }

    @GetMapping("/{id}")
    public ConfirmationDetailResponse getById(@PathVariable Long id) {
        return confirmationService.getById(id);
    }

    @GetMapping("/code/{confirmationCode}")
    public ConfirmationDetailResponse getByCode(@PathVariable String confirmationCode) {
        return confirmationService.getByCode(confirmationCode);
    }

    @GetMapping("/appointment/{appointmentId}")
    public List<ConfirmationResponse> getByAppointmentId(@PathVariable Long appointmentId) {
        return confirmationService.getByAppointmentId(appointmentId);
    }

    @PostMapping("/{id}/confirm")
    public ConfirmationDetailResponse confirm(
            @PathVariable Long id,
            @Valid @RequestBody ConfirmationConfirmRequest request) {
        return confirmationService.confirm(id, request);
    }

    @PostMapping("/{id}/reject")
    public ConfirmationDetailResponse reject(
            @PathVariable Long id,
            @Valid @RequestBody ConfirmationRejectRequest request) {
        return confirmationService.reject(id, request);
    }

    @PostMapping("/{id}/resend")
    public ConfirmationDetailResponse resend(
            @PathVariable Long id,
            @Valid @RequestBody ConfirmationResendRequest request) {
        return confirmationService.resend(id, request);
    }

    @PostMapping("/{id}/cancel")
    public ConfirmationDetailResponse cancel(
            @PathVariable Long id,
            @Valid @RequestBody ConfirmationCancelRequest request) {
        return confirmationService.cancel(id, request);
    }

    @GetMapping("/{id}/history")
    public List<ConfirmationHistoryResponse> getHistory(@PathVariable Long id) {
        return confirmationService.getHistory(id);
    }

    @GetMapping("/{id}/status")
    public ConfirmationStatusResponse getStatus(@PathVariable Long id) {
        return confirmationService.getStatus(id);
    }
}
