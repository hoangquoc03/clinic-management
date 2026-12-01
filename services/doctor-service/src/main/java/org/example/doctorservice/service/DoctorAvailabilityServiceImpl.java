package org.example.doctorservice.service;

import org.example.doctorservice.domain.entity.Doctor;
import org.example.doctorservice.domain.entity.DoctorSchedule;
import org.example.doctorservice.domain.enums.DoctorStatus;
import org.example.doctorservice.domain.enums.LeaveStatus;
import org.example.doctorservice.domain.enums.ScheduleStatus;
import org.example.doctorservice.dto.AvailabilityResponse;
import org.example.doctorservice.exception.InvalidRequestException;
import org.example.doctorservice.repository.DoctorLeaveRepository;
import org.example.doctorservice.repository.DoctorRepository;
import org.example.doctorservice.repository.DoctorScheduleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class DoctorAvailabilityServiceImpl implements DoctorAvailabilityService {

    private final DoctorRepository doctorRepository;
    private final DoctorScheduleRepository scheduleRepository;
    private final DoctorLeaveRepository leaveRepository;

    public DoctorAvailabilityServiceImpl(
            DoctorRepository doctorRepository,
            DoctorScheduleRepository scheduleRepository,
            DoctorLeaveRepository leaveRepository) {
        this.doctorRepository = doctorRepository;
        this.scheduleRepository = scheduleRepository;
        this.leaveRepository = leaveRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public AvailabilityResponse check(Long doctorId, LocalDateTime startDateTime, LocalDateTime endDateTime) {
        if (startDateTime == null || endDateTime == null || !startDateTime.isBefore(endDateTime)) {
            throw new InvalidRequestException("startDateTime must be before endDateTime");
        }
        Doctor doctor = doctorRepository.findByIdAndStatusNot(doctorId, DoctorStatus.DELETED)
                .orElseThrow(() -> new org.example.doctorservice.exception.ResourceNotFoundException(
                        "Doctor " + doctorId + " was not found"));
        if (doctor.getStatus() != DoctorStatus.ACTIVE) {
            return response(doctorId, startDateTime, endDateTime, false, "Doctor is not active");
        }
        if (leaveRepository.findByDoctorIdAndStatusAndStartDateTimeLessThanAndEndDateTimeGreaterThan(
                doctorId, LeaveStatus.ACTIVE, endDateTime, startDateTime).size() > 0) {
            return response(doctorId, startDateTime, endDateTime, false, "Doctor has an active leave");
        }
        if (!startDateTime.toLocalDate().equals(endDateTime.toLocalDate())) {
            return response(doctorId, startDateTime, endDateTime, false,
                    "Availability checks must fit within one calendar day");
        }

        List<DoctorSchedule> schedules = scheduleRepository
                .findByDoctorIdOrderByDayOfWeekAscStartTimeAsc(doctorId);
        boolean coveredBySchedule = schedules.stream().anyMatch(schedule ->
                schedule.getStatus() == ScheduleStatus.ACTIVE
                        && schedule.getDayOfWeek() == startDateTime.getDayOfWeek()
                        && !startDateTime.toLocalDate().isBefore(schedule.getEffectiveFrom())
                        && (schedule.getEffectiveTo() == null
                            || !startDateTime.toLocalDate().isAfter(schedule.getEffectiveTo()))
                        && !startDateTime.toLocalTime().isBefore(schedule.getStartTime())
                        && !endDateTime.toLocalTime().isAfter(schedule.getEndTime()));
        if (!coveredBySchedule) {
            return response(doctorId, startDateTime, endDateTime, false,
                    "Requested time is outside the doctor's active schedule");
        }
        return response(doctorId, startDateTime, endDateTime, true, "Doctor is available");
    }

    private AvailabilityResponse response(
            Long doctorId, LocalDateTime start, LocalDateTime end, boolean available, String reason) {
        return new AvailabilityResponse(doctorId, start, end, available, reason);
    }
}
