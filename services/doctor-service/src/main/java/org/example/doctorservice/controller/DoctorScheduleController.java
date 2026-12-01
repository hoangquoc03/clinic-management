package org.example.doctorservice.controller;

import org.example.doctorservice.dto.ScheduleCreateRequest;
import org.example.doctorservice.dto.ScheduleResponse;
import org.example.doctorservice.dto.ScheduleUpdateRequest;
import org.example.doctorservice.service.DoctorScheduleService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/doctors/{doctorId}/schedules")
public class DoctorScheduleController {

    private final DoctorScheduleService scheduleService;

    public DoctorScheduleController(DoctorScheduleService scheduleService) {
        this.scheduleService = scheduleService;
    }

    @PostMapping
    public ResponseEntity<ScheduleResponse> create(
            @PathVariable Long doctorId, @Valid @RequestBody ScheduleCreateRequest request) {
        ScheduleResponse created = scheduleService.create(doctorId, request);
        return ResponseEntity.created(URI.create(
                "/api/v1/doctors/" + doctorId + "/schedules/" + created.id())).body(created);
    }

    @GetMapping
    public List<ScheduleResponse> list(@PathVariable Long doctorId) {
        return scheduleService.list(doctorId);
    }

    @GetMapping("/{scheduleId}")
    public ScheduleResponse get(@PathVariable Long doctorId, @PathVariable Long scheduleId) {
        return scheduleService.get(doctorId, scheduleId);
    }

    @PutMapping("/{scheduleId}")
    public ScheduleResponse update(
            @PathVariable Long doctorId,
            @PathVariable Long scheduleId,
            @Valid @RequestBody ScheduleUpdateRequest request) {
        return scheduleService.update(doctorId, scheduleId, request);
    }

    @DeleteMapping("/{scheduleId}")
    public ResponseEntity<Void> deactivate(
            @PathVariable Long doctorId, @PathVariable Long scheduleId) {
        scheduleService.deactivate(doctorId, scheduleId);
        return ResponseEntity.noContent().build();
    }
}
