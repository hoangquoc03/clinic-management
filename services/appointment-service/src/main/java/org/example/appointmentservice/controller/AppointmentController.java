package org.example.appointmentservice.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.example.appointmentservice.dto.request.CreateAppointmentRequest;
import org.example.appointmentservice.dto.request.CancelAppointmentRequest;
import org.example.appointmentservice.dto.request.RejectAppointmentRequest;
import org.example.appointmentservice.dto.request.RescheduleAppointmentRequest;
import org.example.appointmentservice.dto.request.UpdateAppointmentRequest;
import org.example.appointmentservice.dto.response.AppointmentHistoryResponse;
import org.example.appointmentservice.dto.response.AppointmentResponse;
import org.example.appointmentservice.dto.response.AppointmentStatusResponse;
import org.example.appointmentservice.dto.response.PageResponse;
import org.example.appointmentservice.enums.AppointmentStatus;
import org.example.appointmentservice.enums.AppointmentType;
import org.example.appointmentservice.exception.BusinessException;
import org.example.appointmentservice.service.AppointmentService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

@RestController
@RequestMapping("/api/v1/appointments")
@Validated
public class AppointmentController {

    private static final int MAX_PAGE_SIZE = 100;
    private static final Set<String> SORT_FIELDS = Set.of(
            "id", "appointmentCode", "appointmentDate", "startTime", "createdAt", "updatedAt", "status"
    );

    private final AppointmentService appointmentService;

    public AppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @PostMapping
    public ResponseEntity<AppointmentResponse> create(@Valid @RequestBody CreateAppointmentRequest request,
                                                       @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        return ResponseEntity.status(HttpStatus.CREATED).body(appointmentService.create(request, idempotencyKey));
    }

    @GetMapping
    public PageResponse<AppointmentResponse> search(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(MAX_PAGE_SIZE) int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDirection,
            @RequestParam(required = false) Long patientId,
            @RequestParam(required = false) Long doctorId,
            @RequestParam(required = false) AppointmentStatus status,
            @RequestParam(required = false) AppointmentType appointmentType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate appointmentDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime createdFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime createdTo) {
        return appointmentService.search(patientId, doctorId, status, appointmentType, appointmentDate,
                startDate, endDate, keyword, createdFrom, createdTo, pageable(page, size, sortBy, sortDirection));
    }

    @GetMapping("/{id}")
    public AppointmentResponse findById(@PathVariable Long id) {
        return appointmentService.findById(id);
    }

    @GetMapping("/code/{appointmentCode}")
    public AppointmentResponse findByCode(@PathVariable String appointmentCode) {
        return appointmentService.findByCode(appointmentCode);
    }

    @GetMapping("/patient/{patientId}")
    public PageResponse<AppointmentResponse> findByPatient(
            @PathVariable Long patientId,
            @RequestParam(required = false) AppointmentStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(MAX_PAGE_SIZE) int size) {
        return appointmentService.findByPatient(patientId, status, startDate, endDate,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
    }

    @GetMapping("/doctor/{doctorId}")
    public PageResponse<AppointmentResponse> findByDoctor(
            @PathVariable Long doctorId,
            @RequestParam(required = false) AppointmentStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(MAX_PAGE_SIZE) int size) {
        return appointmentService.findByDoctor(doctorId, status, startDate, endDate,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
    }

    @GetMapping("/date/{date}")
    public PageResponse<AppointmentResponse> findByDate(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(MAX_PAGE_SIZE) int size) {
        return appointmentService.findByDate(date,
                PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "startTime")));
    }

    @PutMapping("/{id}")
    public AppointmentResponse update(@PathVariable Long id,
                                      @Valid @RequestBody UpdateAppointmentRequest request) {
        return appointmentService.update(id, request);
    }

    @PostMapping("/{id}/confirm")
    public AppointmentResponse confirm(@PathVariable Long id) {
        return appointmentService.confirm(id);
    }

    @PostMapping("/{id}/check-in")
    public AppointmentResponse checkIn(@PathVariable Long id) {
        return appointmentService.checkIn(id);
    }

    @PostMapping("/{id}/start")
    public AppointmentResponse start(@PathVariable Long id) {
        return appointmentService.start(id);
    }

    @PostMapping("/{id}/complete")
    public AppointmentResponse complete(@PathVariable Long id) {
        return appointmentService.complete(id);
    }

    @PostMapping("/{id}/cancel")
    public AppointmentResponse cancel(@PathVariable Long id,
                                      @Valid @RequestBody CancelAppointmentRequest request) {
        return appointmentService.cancel(id, request);
    }

    @PostMapping("/{id}/reject")
    public AppointmentResponse reject(@PathVariable Long id,
                                      @Valid @RequestBody RejectAppointmentRequest request) {
        return appointmentService.reject(id, request);
    }

    @PostMapping("/{id}/no-show")
    public AppointmentResponse noShow(@PathVariable Long id) {
        return appointmentService.noShow(id);
    }

    @PatchMapping("/{id}/reschedule")
    public AppointmentResponse reschedule(@PathVariable Long id,
                                          @Valid @RequestBody RescheduleAppointmentRequest request) {
        return appointmentService.reschedule(id, request);
    }

    @GetMapping("/{id}/history")
    public java.util.List<AppointmentHistoryResponse> history(@PathVariable Long id) {
        return appointmentService.history(id);
    }

    @GetMapping("/{id}/status")
    public AppointmentStatusResponse status(@PathVariable Long id) {
        return appointmentService.status(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> softDelete(@PathVariable Long id) {
        appointmentService.softDelete(id);
        return ResponseEntity.noContent().build();
    }

    private Pageable pageable(int page, int size, String sortBy, String sortDirection) {
        if (!SORT_FIELDS.contains(sortBy)) {
            throw new BusinessException("Unsupported sort field");
        }
        Sort.Direction direction;
        try {
            direction = Sort.Direction.fromString(sortDirection);
        } catch (IllegalArgumentException ex) {
            throw new BusinessException("sortDirection must be asc or desc");
        }
        return PageRequest.of(page, size, Sort.by(direction, sortBy));
    }
}
