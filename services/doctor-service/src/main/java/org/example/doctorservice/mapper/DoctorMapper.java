package org.example.doctorservice.mapper;

import org.example.doctorservice.domain.entity.Doctor;
import org.example.doctorservice.domain.entity.DoctorLeave;
import org.example.doctorservice.domain.entity.DoctorSchedule;
import org.example.doctorservice.domain.enums.DoctorStatus;
import org.example.doctorservice.domain.enums.LeaveStatus;
import org.example.doctorservice.domain.enums.ScheduleStatus;
import org.example.doctorservice.dto.DoctorCreateRequest;
import org.example.doctorservice.dto.DoctorResponse;
import org.example.doctorservice.dto.DoctorUpdateRequest;
import org.example.doctorservice.dto.LeaveCreateRequest;
import org.example.doctorservice.dto.LeaveResponse;
import org.example.doctorservice.dto.ScheduleCreateRequest;
import org.example.doctorservice.dto.ScheduleResponse;
import org.example.doctorservice.dto.ScheduleUpdateRequest;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class DoctorMapper {

    public Doctor toEntity(DoctorCreateRequest request) {
        Doctor doctor = new Doctor();
        doctor.setDoctorCode(request.doctorCode().trim().toUpperCase(Locale.ROOT));
        doctor.setFullName(request.fullName().trim());
        doctor.setEmail(request.email().trim().toLowerCase());
        doctor.setPhoneNumber(request.phoneNumber().trim());
        doctor.setGender(request.gender());
        doctor.setDateOfBirth(request.dateOfBirth());
        doctor.setSpecialty(request.specialty().trim());
        doctor.setQualification(trimToNull(request.qualification()));
        doctor.setYearsOfExperience(request.yearsOfExperience());
        doctor.setDescription(trimToNull(request.description()));
        doctor.setAvatarUrl(trimToNull(request.avatarUrl()));
        doctor.setStatus(DoctorStatus.ACTIVE);
        return doctor;
    }

    public void update(Doctor doctor, DoctorUpdateRequest request) {
        doctor.setDoctorCode(request.doctorCode().trim().toUpperCase(Locale.ROOT));
        doctor.setFullName(request.fullName().trim());
        doctor.setEmail(request.email().trim().toLowerCase());
        doctor.setPhoneNumber(request.phoneNumber().trim());
        doctor.setGender(request.gender());
        doctor.setDateOfBirth(request.dateOfBirth());
        doctor.setSpecialty(request.specialty().trim());
        doctor.setQualification(trimToNull(request.qualification()));
        doctor.setYearsOfExperience(request.yearsOfExperience());
        doctor.setDescription(trimToNull(request.description()));
        doctor.setAvatarUrl(trimToNull(request.avatarUrl()));
        doctor.setStatus(request.status());
    }

    public DoctorResponse toResponse(Doctor doctor) {
        return new DoctorResponse(
                doctor.getId(), doctor.getDoctorCode(), doctor.getFullName(), doctor.getEmail(),
                doctor.getPhoneNumber(), doctor.getGender(), doctor.getDateOfBirth(),
                doctor.getSpecialty(), doctor.getQualification(), doctor.getYearsOfExperience(),
                doctor.getDescription(), doctor.getAvatarUrl(), doctor.getStatus(),
                doctor.getCreatedAt(), doctor.getUpdatedAt());
    }

    public DoctorSchedule toEntity(ScheduleCreateRequest request, Doctor doctor) {
        DoctorSchedule schedule = new DoctorSchedule();
        schedule.setDoctor(doctor);
        schedule.setDayOfWeek(request.dayOfWeek());
        schedule.setStartTime(request.startTime());
        schedule.setEndTime(request.endTime());
        schedule.setSlotDurationMinutes(request.slotDurationMinutes());
        schedule.setEffectiveFrom(request.effectiveFrom());
        schedule.setEffectiveTo(request.effectiveTo());
        schedule.setStatus(ScheduleStatus.ACTIVE);
        return schedule;
    }

    public void update(DoctorSchedule schedule, ScheduleUpdateRequest request) {
        schedule.setDayOfWeek(request.dayOfWeek());
        schedule.setStartTime(request.startTime());
        schedule.setEndTime(request.endTime());
        schedule.setSlotDurationMinutes(request.slotDurationMinutes());
        schedule.setEffectiveFrom(request.effectiveFrom());
        schedule.setEffectiveTo(request.effectiveTo());
        schedule.setStatus(request.status());
    }

    public ScheduleResponse toResponse(DoctorSchedule schedule) {
        return new ScheduleResponse(
                schedule.getId(), schedule.getDoctor().getId(), schedule.getDayOfWeek(),
                schedule.getStartTime(), schedule.getEndTime(), schedule.getSlotDurationMinutes(),
                schedule.getEffectiveFrom(), schedule.getEffectiveTo(), schedule.getStatus(),
                schedule.getCreatedAt(), schedule.getUpdatedAt());
    }

    public DoctorLeave toEntity(LeaveCreateRequest request, Doctor doctor) {
        DoctorLeave leave = new DoctorLeave();
        leave.setDoctor(doctor);
        leave.setStartDateTime(request.startDateTime());
        leave.setEndDateTime(request.endDateTime());
        leave.setReason(request.reason().trim());
        leave.setLeaveType(request.leaveType());
        leave.setStatus(LeaveStatus.ACTIVE);
        return leave;
    }

    public LeaveResponse toResponse(DoctorLeave leave) {
        return new LeaveResponse(
                leave.getId(), leave.getDoctor().getId(), leave.getStartDateTime(),
                leave.getEndDateTime(), leave.getReason(), leave.getLeaveType(), leave.getStatus(),
                leave.getCreatedAt(), leave.getUpdatedAt());
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
