package org.example.doctorservice.controller;

import org.example.doctorservice.dto.LeaveCreateRequest;
import org.example.doctorservice.dto.LeaveResponse;
import org.example.doctorservice.service.DoctorLeaveService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/doctors/{doctorId}/leaves")
public class DoctorLeaveController {

    private final DoctorLeaveService leaveService;

    public DoctorLeaveController(DoctorLeaveService leaveService) {
        this.leaveService = leaveService;
    }

    @PostMapping
    public ResponseEntity<LeaveResponse> create(
            @PathVariable Long doctorId, @Valid @RequestBody LeaveCreateRequest request) {
        LeaveResponse created = leaveService.create(doctorId, request);
        return ResponseEntity.created(URI.create(
                "/api/v1/doctors/" + doctorId + "/leaves/" + created.id())).body(created);
    }

    @GetMapping
    public List<LeaveResponse> list(@PathVariable Long doctorId) {
        return leaveService.list(doctorId);
    }

    @GetMapping("/{leaveId}")
    public LeaveResponse get(@PathVariable Long doctorId, @PathVariable Long leaveId) {
        return leaveService.get(doctorId, leaveId);
    }

    @PatchMapping("/{leaveId}/cancel")
    public LeaveResponse cancel(@PathVariable Long doctorId, @PathVariable Long leaveId) {
        return leaveService.cancel(doctorId, leaveId);
    }
}
