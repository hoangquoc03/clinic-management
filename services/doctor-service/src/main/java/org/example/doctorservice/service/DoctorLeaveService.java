package org.example.doctorservice.service;

import org.example.doctorservice.dto.LeaveCreateRequest;
import org.example.doctorservice.dto.LeaveResponse;

import java.time.LocalDateTime;
import java.util.List;

public interface DoctorLeaveService {

    LeaveResponse create(Long doctorId, LeaveCreateRequest request);

    List<LeaveResponse> list(Long doctorId);

    LeaveResponse get(Long doctorId, Long leaveId);

    LeaveResponse cancel(Long doctorId, Long leaveId);

    boolean isOnLeave(Long doctorId, LocalDateTime at);
}
