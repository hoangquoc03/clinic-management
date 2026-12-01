package org.example.doctorservice;

import org.example.doctorservice.domain.entity.Doctor;
import org.example.doctorservice.domain.entity.DoctorLeave;
import org.example.doctorservice.domain.enums.DoctorStatus;
import org.example.doctorservice.domain.enums.Gender;
import org.example.doctorservice.domain.enums.LeaveStatus;
import org.example.doctorservice.dto.AvailabilityResponse;
import org.example.doctorservice.dto.DoctorCreateRequest;
import org.example.doctorservice.exception.DuplicateResourceException;
import org.example.doctorservice.mapper.DoctorMapper;
import org.example.doctorservice.repository.DoctorLeaveRepository;
import org.example.doctorservice.repository.DoctorRepository;
import org.example.doctorservice.repository.DoctorScheduleRepository;
import org.example.doctorservice.service.DoctorAvailabilityServiceImpl;
import org.example.doctorservice.service.DoctorServiceImpl;
import org.example.doctorservice.dto.DoctorSearchRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DoctorServiceApplicationTests {

    @Test
    void databaseConfigurationUsesEnvironmentPlaceholdersWithoutDefaultPassword() throws Exception {
        String properties = Files.readString(
                Path.of("src/main/resources/application.properties"));

        org.junit.jupiter.api.Assertions.assertTrue(
                properties.contains("spring.datasource.username=${DB_USERNAME:postgres}"));
        org.junit.jupiter.api.Assertions.assertTrue(
                properties.contains("spring.datasource.password=${DB_PASSWORD}"));
    }

    @Mock
    private DoctorRepository doctorRepository;

    @Mock
    private DoctorLeaveRepository leaveRepository;

    @Mock
    private DoctorScheduleRepository scheduleRepository;

    private DoctorServiceImpl doctorService;

    @BeforeEach
    void setUp() {
        doctorService = new DoctorServiceImpl(doctorRepository, new DoctorMapper());
    }

    @Test
    void createRejectsDuplicateDoctorCode() {
        when(doctorRepository.existsByDoctorCodeIgnoreCase("DOC-1")).thenReturn(true);
        DoctorCreateRequest request = new DoctorCreateRequest(
                "DOC-1", "Doctor One", "doctor@example.com", "+84901234567",
                Gender.OTHER, null, "General", null, 2, null, null);

        assertThrows(DuplicateResourceException.class, () -> doctorService.create(request));
        verify(doctorRepository, never()).save(any(Doctor.class));
    }

    @Test
    void availabilityRejectsDoctorDuringActiveLeave() {
        Doctor doctor = new Doctor();
        doctor.setStatus(DoctorStatus.ACTIVE);
        when(doctorRepository.findByIdAndStatusNot(7L, DoctorStatus.DELETED))
                .thenReturn(Optional.of(doctor));
        when(leaveRepository.findByDoctorIdAndStatusAndStartDateTimeLessThanAndEndDateTimeGreaterThan(
                7L,
                LeaveStatus.ACTIVE,
                LocalDateTime.parse("2026-11-21T11:00:00"),
                LocalDateTime.parse("2026-11-21T10:00:00")))
                .thenReturn(java.util.List.of(new DoctorLeave()));
        DoctorAvailabilityServiceImpl availabilityService = new DoctorAvailabilityServiceImpl(
                doctorRepository, scheduleRepository, leaveRepository);

        AvailabilityResponse response = availabilityService.check(
                7L, LocalDateTime.parse("2026-11-21T10:00:00"),
                LocalDateTime.parse("2026-11-21T11:00:00"));

        assertFalse(response.available());
        assertEquals("Doctor has an active leave", response.reason());
        verify(scheduleRepository, never()).findByDoctorIdOrderByDayOfWeekAscStartTimeAsc(7L);
    }

    @Test
    void searchPreservesPaginationAndSorting() {
        Pageable expectedPageable = PageRequest.of(2, 5, Sort.by(Sort.Direction.DESC, "specialty"));
        when(doctorRepository.findAll(
                ArgumentMatchers.<Specification<Doctor>>any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(), expectedPageable, 0));
        DoctorSearchRequest request = new DoctorSearchRequest();
        request.setPage(2);
        request.setSize(5);
        request.setSortBy("specialty");
        request.setSortDirection("DESC");

        Page<org.example.doctorservice.dto.DoctorResponse> result = doctorService.search(request);

        assertEquals(2, result.getNumber());
        assertEquals(5, result.getSize());
        verify(doctorRepository).findAll(
                ArgumentMatchers.<Specification<Doctor>>any(), eq(expectedPageable));
    }
}
