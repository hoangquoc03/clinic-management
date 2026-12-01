package org.example.doctorservice.service;

import org.example.doctorservice.dto.ScheduleCreateRequest;
import org.example.doctorservice.dto.ScheduleResponse;
import org.example.doctorservice.dto.ScheduleUpdateRequest;

import java.util.List;

public interface DoctorScheduleService {

    ScheduleResponse create(Long doctorId, ScheduleCreateRequest request);

    List<ScheduleResponse> list(Long doctorId);

    ScheduleResponse get(Long doctorId, Long scheduleId);

    ScheduleResponse update(Long doctorId, Long scheduleId, ScheduleUpdateRequest request);

    void deactivate(Long doctorId, Long scheduleId);
}
