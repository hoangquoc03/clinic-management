package org.example.patientservice.controller;

import org.example.patientservice.dto.PatientCreateRequest;
import org.example.patientservice.dto.PatientResponse;
import org.example.patientservice.dto.AppointmentPatientResponse;
import org.example.patientservice.dto.ConfirmationPatientResponse;
import org.example.patientservice.dto.PatientSearchRequest;
import org.example.patientservice.dto.PatientStatusUpdateRequest;
import org.example.patientservice.dto.PatientUpdateRequest;
import org.example.patientservice.service.PatientService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@Validated
@RestController
@RequestMapping("/api/v1/patients")
public class PatientController {
    private final PatientService patientService;

    public PatientController(PatientService patientService) {
        this.patientService = patientService;
    }

    @PostMapping
    public ResponseEntity<PatientResponse> create(@Valid @RequestBody PatientCreateRequest request) {
        PatientResponse created = patientService.create(request);
        return ResponseEntity.created(URI.create("/api/v1/patients/" + created.id())).body(created);
    }

    @GetMapping
    public Page<PatientResponse> search(@Valid @ModelAttribute PatientSearchRequest request) {
        return patientService.search(request);
    }

    @GetMapping("/{id}")
    public PatientResponse getById(@PathVariable Long id) {
        return patientService.getById(id);
    }

    @GetMapping("/code/{patientCode}")
    public PatientResponse getByCode(@PathVariable String patientCode) {
        return patientService.getByCode(patientCode);
    }

    @PutMapping("/{id}")
    public PatientResponse update(@PathVariable Long id,
                                  @Valid @RequestBody PatientUpdateRequest request) {
        return patientService.update(id, request);
    }

    @PatchMapping("/{id}/status")
    public PatientResponse updateStatus(@PathVariable Long id,
                                        @Valid @RequestBody PatientStatusUpdateRequest request) {
        return patientService.updateStatus(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        patientService.softDelete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/internal/{id}/appointment")
    public AppointmentPatientResponse getAppointmentProfile(@PathVariable Long id) {
        return patientService.getAppointmentProfile(id);
    }

    @GetMapping("/internal/{id}/confirmation")
    public ConfirmationPatientResponse getConfirmationProfile(@PathVariable Long id) {
        return patientService.getConfirmationProfile(id);
    }
}
