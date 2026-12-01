package org.example.doctorservice.controller;

import org.example.doctorservice.dto.AvailabilityResponse;
import org.example.doctorservice.dto.DoctorCreateRequest;
import org.example.doctorservice.dto.DoctorResponse;
import org.example.doctorservice.dto.DoctorSearchRequest;
import org.example.doctorservice.dto.DoctorUpdateRequest;
import org.example.doctorservice.service.DoctorAvailabilityService;
import org.example.doctorservice.service.DoctorService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.time.LocalDateTime;

@Validated
@RestController
@RequestMapping("/api/v1/doctors")
public class DoctorController {

    private final DoctorService doctorService;
    private final DoctorAvailabilityService availabilityService;

    public DoctorController(DoctorService doctorService, DoctorAvailabilityService availabilityService) {
        this.doctorService = doctorService;
        this.availabilityService = availabilityService;
    }

    @PostMapping
    public ResponseEntity<DoctorResponse> create(@Valid @RequestBody DoctorCreateRequest request) {
        DoctorResponse created = doctorService.create(request);
        return ResponseEntity.created(URI.create("/api/v1/doctors/" + created.id())).body(created);
    }

    @GetMapping
    public Page<DoctorResponse> search(@Valid @ModelAttribute DoctorSearchRequest request) {
        return doctorService.search(request);
    }

    @GetMapping("/{id}")
    public DoctorResponse getById(@PathVariable Long id) {
        return doctorService.getById(id);
    }

    @PutMapping("/{id}")
    public DoctorResponse update(@PathVariable Long id, @Valid @RequestBody DoctorUpdateRequest request) {
        return doctorService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        doctorService.softDelete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{doctorId}/availability")
    public AvailabilityResponse availability(
            @PathVariable Long doctorId,
            @RequestParam @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime startDateTime,
            @RequestParam @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime endDateTime) {
        return availabilityService.check(doctorId, startDateTime, endDateTime);
    }
}
