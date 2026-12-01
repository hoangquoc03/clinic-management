package org.example.doctorservice;

import org.example.doctorservice.domain.entity.Doctor;
import org.example.doctorservice.domain.entity.DoctorSchedule;
import org.example.doctorservice.domain.enums.DoctorStatus;
import org.example.doctorservice.domain.enums.ScheduleStatus;
import org.example.doctorservice.dto.ScheduleCreateRequest;
import org.example.doctorservice.dto.ScheduleResponse;
import org.example.doctorservice.dto.ScheduleUpdateRequest;
import org.example.doctorservice.exception.BusinessException;
import org.example.doctorservice.exception.ResourceNotFoundException;
import org.example.doctorservice.mapper.DoctorMapper;
import org.example.doctorservice.repository.DoctorLeaveRepository;
import org.example.doctorservice.repository.DoctorScheduleRepository;
import org.example.doctorservice.repository.DoctorScheduleSpecifications;
import org.example.doctorservice.service.DoctorScheduleServiceImpl;
import org.example.doctorservice.service.DoctorServiceImpl;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Root;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DoctorScheduleServiceTest {

    @Mock
    private DoctorServiceImpl doctorService;

    @Mock
    private DoctorScheduleRepository scheduleRepository;

    @Mock
    private DoctorLeaveRepository leaveRepository;

    private DoctorScheduleServiceImpl scheduleService;
    private Doctor doctor;

    @BeforeEach
    void setUp() {
        scheduleService = new DoctorScheduleServiceImpl(
                doctorService, scheduleRepository, leaveRepository, new DoctorMapper());
        doctor = new Doctor();
        ReflectionTestUtils.setField(doctor, "id", 2L);
        doctor.setStatus(DoctorStatus.ACTIVE);
        lenient().when(doctorService.requireActiveDoctor(2L)).thenReturn(doctor);
    }

    @Test
    void createSavesScheduleWhenNoOverlapExists() {
        when(scheduleRepository.count(anySpecification())).thenReturn(0L);
        when(leaveRepository.findByDoctorIdOrderByStartDateTimeDesc(2L)).thenReturn(List.of());
        when(scheduleRepository.saveAndFlush(any(DoctorSchedule.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        scheduleService.create(2L, createRequest(LocalTime.of(8, 0), LocalTime.NOON,
                LocalDate.of(2026, 11, 23), LocalDate.of(2026, 12, 31)));

        verify(scheduleRepository).saveAndFlush(any(DoctorSchedule.class));
    }

    @Test
    void createRejectsOverlapOnSameDayAndTime() {
        when(scheduleRepository.count(anySpecification())).thenReturn(1L);

        assertThrows(BusinessException.class, () -> scheduleService.create(
                2L, createRequest(LocalTime.of(8, 0), LocalTime.NOON,
                        LocalDate.of(2026, 11, 23), LocalDate.of(2026, 12, 31))));

        verify(scheduleRepository, never()).saveAndFlush(any(DoctorSchedule.class));
    }

    @Test
    void createAllowsNonOverlappingTimeRange() {
        when(scheduleRepository.count(anySpecification())).thenReturn(0L);
        when(leaveRepository.findByDoctorIdOrderByStartDateTimeDesc(2L)).thenReturn(List.of());
        when(scheduleRepository.saveAndFlush(any(DoctorSchedule.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        scheduleService.create(2L, createRequest(LocalTime.NOON, LocalTime.of(16, 0),
                LocalDate.of(2026, 11, 23), LocalDate.of(2026, 12, 31)));

        verify(scheduleRepository).saveAndFlush(any(DoctorSchedule.class));
    }

    @Test
    void createAllowsNonOverlappingEffectiveDateRange() {
        when(scheduleRepository.count(anySpecification())).thenReturn(0L);
        when(leaveRepository.findByDoctorIdOrderByStartDateTimeDesc(2L)).thenReturn(List.of());
        when(scheduleRepository.saveAndFlush(any(DoctorSchedule.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        scheduleService.create(2L, createRequest(LocalTime.of(8, 0), LocalTime.NOON,
                LocalDate.of(2027, 1, 4), LocalDate.of(2027, 2, 1)));

        verify(scheduleRepository).saveAndFlush(any(DoctorSchedule.class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void updateExcludesTheScheduleBeingUpdatedFromOverlapCheck() {
        DoctorSchedule existing = new DoctorSchedule();
        existing.setDoctor(doctor);
        existing.setDayOfWeek(DayOfWeek.MONDAY);
        existing.setStartTime(LocalTime.of(8, 0));
        existing.setEndTime(LocalTime.NOON);
        existing.setSlotDurationMinutes(30);
        existing.setEffectiveFrom(LocalDate.of(2026, 11, 23));
        existing.setEffectiveTo(LocalDate.of(2026, 12, 31));
        existing.setStatus(ScheduleStatus.ACTIVE);
        when(scheduleRepository.findById(41L)).thenReturn(Optional.of(existing));
        when(scheduleRepository.count(anySpecification())).thenReturn(0L);
        when(leaveRepository.findByDoctorIdOrderByStartDateTimeDesc(2L)).thenReturn(List.of());
        when(scheduleRepository.saveAndFlush(any(DoctorSchedule.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        scheduleService.update(2L, 41L, new ScheduleUpdateRequest(
                DayOfWeek.MONDAY, LocalTime.of(8, 0), LocalTime.NOON, 30,
                LocalDate.of(2026, 11, 23), LocalDate.of(2026, 12, 31), ScheduleStatus.ACTIVE));

        ArgumentCaptor<Specification<DoctorSchedule>> specification =
                ArgumentCaptor.forClass(Specification.class);
        verify(scheduleRepository).count(specification.capture());
        Root<DoctorSchedule> root = mock(Root.class, RETURNS_DEEP_STUBS);
        CriteriaBuilder criteriaBuilder = mock(CriteriaBuilder.class);
        specification.getValue().toPredicate(root, null, criteriaBuilder);
        verify(root).get("id");
        verify(criteriaBuilder).notEqual(any(), eq(41L));
    }

    @Test
    void getReturnsScheduleOwnedByRequestedDoctor() {
        DoctorSchedule schedule = scheduleOwnedBy(doctor);
        ReflectionTestUtils.setField(schedule, "id", 1L);
        when(doctorService.requireExistingDoctor(2L)).thenReturn(doctor);
        when(scheduleRepository.findById(1L)).thenReturn(Optional.of(schedule));

        ScheduleResponse response = scheduleService.get(2L, 1L);

        org.junit.jupiter.api.Assertions.assertEquals(1L, response.id());
        org.junit.jupiter.api.Assertions.assertEquals(2L, response.doctorId());
    }

    @Test
    void getReturnsNotFoundWhenScheduleDoesNotExist() {
        when(doctorService.requireExistingDoctor(2L)).thenReturn(doctor);
        when(scheduleRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> scheduleService.get(2L, 1L));
    }

    @Test
    void getReturnsNotFoundWhenScheduleBelongsToAnotherDoctor() {
        Doctor otherDoctor = new Doctor();
        ReflectionTestUtils.setField(otherDoctor, "id", 3L);
        DoctorSchedule schedule = scheduleOwnedBy(otherDoctor);
        when(doctorService.requireExistingDoctor(2L)).thenReturn(doctor);
        when(scheduleRepository.findById(1L)).thenReturn(Optional.of(schedule));

        assertThrows(ResourceNotFoundException.class, () -> scheduleService.get(2L, 1L));
    }

    private DoctorSchedule scheduleOwnedBy(Doctor owner) {
        DoctorSchedule schedule = new DoctorSchedule();
        schedule.setDoctor(owner);
        schedule.setDayOfWeek(DayOfWeek.MONDAY);
        schedule.setStartTime(LocalTime.of(8, 0));
        schedule.setEndTime(LocalTime.NOON);
        schedule.setSlotDurationMinutes(30);
        schedule.setEffectiveFrom(LocalDate.of(2026, 11, 23));
        schedule.setEffectiveTo(LocalDate.of(2026, 12, 31));
        schedule.setStatus(ScheduleStatus.ACTIVE);
        return schedule;
    }

    private ScheduleCreateRequest createRequest(
            LocalTime startTime, LocalTime endTime, LocalDate effectiveFrom, LocalDate effectiveTo) {
        return new ScheduleCreateRequest(
                DayOfWeek.MONDAY, startTime, endTime, 30, effectiveFrom, effectiveTo);
    }

    private Specification<DoctorSchedule> anySpecification() {
        return any();
    }
}
