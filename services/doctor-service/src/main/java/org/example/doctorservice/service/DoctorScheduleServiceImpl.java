package org.example.doctorservice.service;

import org.example.doctorservice.domain.entity.Doctor;
import org.example.doctorservice.domain.entity.DoctorLeave;
import org.example.doctorservice.domain.entity.DoctorSchedule;
import org.example.doctorservice.domain.enums.DoctorStatus;
import org.example.doctorservice.domain.enums.LeaveStatus;
import org.example.doctorservice.domain.enums.ScheduleStatus;
import org.example.doctorservice.dto.ScheduleCreateRequest;
import org.example.doctorservice.dto.ScheduleResponse;
import org.example.doctorservice.dto.ScheduleUpdateRequest;
import org.example.doctorservice.exception.BusinessException;
import org.example.doctorservice.exception.InvalidRequestException;
import org.example.doctorservice.exception.ResourceNotFoundException;
import org.example.doctorservice.mapper.DoctorMapper;
import org.example.doctorservice.repository.DoctorLeaveRepository;
import org.example.doctorservice.repository.DoctorScheduleRepository;
import org.example.doctorservice.repository.DoctorScheduleSpecifications;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

@Service
public class DoctorScheduleServiceImpl implements DoctorScheduleService {

    private final DoctorServiceImpl doctorService;
    private final DoctorScheduleRepository scheduleRepository;
    private final DoctorLeaveRepository leaveRepository;
    private final DoctorMapper doctorMapper;

    public DoctorScheduleServiceImpl(
            DoctorServiceImpl doctorService,
            DoctorScheduleRepository scheduleRepository,
            DoctorLeaveRepository leaveRepository,
            DoctorMapper doctorMapper) {
        this.doctorService = doctorService;
        this.scheduleRepository = scheduleRepository;
        this.leaveRepository = leaveRepository;
        this.doctorMapper = doctorMapper;
    }

    @Override
    @Transactional
    public ScheduleResponse create(Long doctorId, ScheduleCreateRequest request) {
        Doctor doctor = doctorService.requireActiveDoctor(doctorId);
        validateTimeRange(request.startTime(), request.endTime(), request.effectiveFrom(), request.effectiveTo());
        ensureNoScheduleConflict(doctorId, request.dayOfWeek(), request.effectiveFrom(),
                request.effectiveTo(), request.startTime(), request.endTime(), null);
        DoctorSchedule schedule = doctorMapper.toEntity(request, doctor);
        ensureNoLeaveConflict(schedule);
        return doctorMapper.toResponse(scheduleRepository.saveAndFlush(schedule));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ScheduleResponse> list(Long doctorId) {
        doctorService.requireExistingDoctor(doctorId);
        return scheduleRepository.findByDoctorIdOrderByDayOfWeekAscStartTimeAsc(doctorId)
                .stream().map(doctorMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ScheduleResponse get(Long doctorId, Long scheduleId) {
        doctorService.requireExistingDoctor(doctorId);
        return doctorMapper.toResponse(findSchedule(doctorId, scheduleId));
    }

    @Override
    @Transactional
    public ScheduleResponse update(Long doctorId, Long scheduleId, ScheduleUpdateRequest request) {
        doctorService.requireActiveDoctor(doctorId);
        DoctorSchedule schedule = findSchedule(doctorId, scheduleId);
        validateTimeRange(request.startTime(), request.endTime(), request.effectiveFrom(), request.effectiveTo());
        if (request.status() == ScheduleStatus.ACTIVE) {
            ensureNoScheduleConflict(doctorId, request.dayOfWeek(), request.effectiveFrom(),
                    request.effectiveTo(), request.startTime(), request.endTime(), scheduleId);
        }
        doctorMapper.update(schedule, request);
        if (schedule.getStatus() == ScheduleStatus.ACTIVE) {
            ensureNoLeaveConflict(schedule);
        }
        return doctorMapper.toResponse(scheduleRepository.saveAndFlush(schedule));
    }

    @Override
    @Transactional
    public void deactivate(Long doctorId, Long scheduleId) {
        doctorService.requireExistingDoctor(doctorId);
        DoctorSchedule schedule = findSchedule(doctorId, scheduleId);
        schedule.setStatus(ScheduleStatus.INACTIVE);
        scheduleRepository.save(schedule);
    }

    private void ensureNoScheduleConflict(
            Long doctorId,
            java.time.DayOfWeek dayOfWeek,
            LocalDate effectiveFrom,
            LocalDate effectiveTo,
            LocalTime startTime,
            LocalTime endTime,
            Long excludeId) {
        if (scheduleRepository.count(DoctorScheduleSpecifications.overlapping(
                doctorId, dayOfWeek, effectiveFrom, effectiveTo, startTime, endTime, excludeId)) > 0) {
            throw new BusinessException("The schedule overlaps an existing active schedule");
        }
    }

    private void ensureNoLeaveConflict(DoctorSchedule schedule) {
        List<DoctorLeave> activeLeaves = leaveRepository
                .findByDoctorIdOrderByStartDateTimeDesc(schedule.getDoctor().getId()).stream()
                .filter(leave -> leave.getStatus() == LeaveStatus.ACTIVE)
                .toList();
        for (DoctorLeave leave : activeLeaves) {
            if (overlapsRecurringSchedule(schedule, leave)) {
                throw new BusinessException("The schedule overlaps a registered doctor leave");
            }
        }
    }

    private boolean overlapsRecurringSchedule(DoctorSchedule schedule, DoctorLeave leave) {
        LocalDate from = later(schedule.getEffectiveFrom(), leave.getStartDateTime().toLocalDate());
        LocalDate leaveLastDate = leave.getEndDateTime().toLocalDate();
        LocalDate through = schedule.getEffectiveTo() == null
                ? leaveLastDate
                : earlier(schedule.getEffectiveTo(), leaveLastDate);
        if (from.isAfter(through)) {
            return false;
        }

        LocalDate first = from.with(TemporalAdjusters.nextOrSame(schedule.getDayOfWeek()));
        if (first.isAfter(through)) {
            return false;
        }
        LocalDate last = through.with(TemporalAdjusters.previousOrSame(schedule.getDayOfWeek()));
        if (first.equals(last)) {
            return overlapsOnDate(schedule, leave, first);
        }
        if (overlapsOnDate(schedule, leave, first) || overlapsOnDate(schedule, leave, last)) {
            return true;
        }
        return first.plusWeeks(1).isBefore(last);
    }

    private boolean overlapsOnDate(DoctorSchedule schedule, DoctorLeave leave, LocalDate date) {
        LocalDateTime scheduleStart = date.atTime(schedule.getStartTime());
        LocalDateTime scheduleEnd = date.atTime(schedule.getEndTime());
        return scheduleStart.isBefore(leave.getEndDateTime())
                && scheduleEnd.isAfter(leave.getStartDateTime());
    }

    private void validateTimeRange(
            LocalTime startTime, LocalTime endTime, LocalDate effectiveFrom, LocalDate effectiveTo) {
        if (!startTime.isBefore(endTime)) {
            throw new InvalidRequestException("startTime must be before endTime");
        }
        if (effectiveTo != null && effectiveFrom.isAfter(effectiveTo)) {
            throw new InvalidRequestException("effectiveFrom must not be after effectiveTo");
        }
    }

    private DoctorSchedule findSchedule(Long doctorId, Long scheduleId) {
        DoctorSchedule schedule = scheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new ResourceNotFoundException("Schedule " + scheduleId + " was not found"));
        if (!schedule.getDoctor().getId().equals(doctorId)) {
            throw new ResourceNotFoundException("Schedule " + scheduleId + " was not found for doctor " + doctorId);
        }
        return schedule;
    }

    private LocalDate later(LocalDate left, LocalDate right) {
        return left.isAfter(right) ? left : right;
    }

    private LocalDate earlier(LocalDate left, LocalDate right) {
        return left.isBefore(right) ? left : right;
    }
}
