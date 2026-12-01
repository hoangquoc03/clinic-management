package org.example.doctorservice;

import org.example.doctorservice.domain.entity.DoctorSchedule;
import org.example.doctorservice.domain.enums.ScheduleStatus;
import org.example.doctorservice.repository.DoctorScheduleSpecifications;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.jpa.domain.Specification;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class DoctorScheduleSpecificationsTest {

    @Test
    @SuppressWarnings("unchecked")
    void overlapSpecificationRequiresIntersectingTimeAndEffectiveRanges() {
        Long doctorId = 2L;
        Long excludeId = 41L;
        LocalDate effectiveFrom = LocalDate.of(2026, 11, 23);
        LocalDate effectiveTo = LocalDate.of(2026, 12, 31);
        LocalTime startTime = LocalTime.of(8, 0);
        LocalTime endTime = LocalTime.NOON;
        CriteriaBuilder criteriaBuilder = mock(CriteriaBuilder.class);
        Root<DoctorSchedule> root = mock(Root.class, RETURNS_DEEP_STUBS);
        Specification<DoctorSchedule> specification = DoctorScheduleSpecifications.overlapping(
                doctorId, DayOfWeek.MONDAY, effectiveFrom, effectiveTo,
                startTime, endTime, excludeId);

        specification.toPredicate(root, null, criteriaBuilder);

        verify(criteriaBuilder).equal(any(), eq(doctorId));
        verify(criteriaBuilder).equal(any(), eq(DayOfWeek.MONDAY));
        verify(criteriaBuilder).equal(any(), eq(ScheduleStatus.ACTIVE));
        verify(criteriaBuilder).lessThanOrEqualTo(any(), eq(effectiveTo));
        verify(criteriaBuilder).greaterThanOrEqualTo(any(), eq(effectiveFrom));
        verify(criteriaBuilder).lessThan(any(), eq(endTime));
        verify(criteriaBuilder).greaterThan(any(), eq(startTime));
        verify(criteriaBuilder).notEqual(any(), eq(excludeId));

        ArgumentCaptor<Predicate[]> predicates = ArgumentCaptor.forClass(Predicate[].class);
        verify(criteriaBuilder).and(predicates.capture());
        assertEquals(8, predicates.getValue().length);
    }

    @Test
    @SuppressWarnings("unchecked")
    void nullEffectiveToAndExcludeIdAreOmittedInsteadOfBoundAsNullableParameters() {
        LocalDate effectiveFrom = LocalDate.of(2026, 11, 23);
        LocalTime startTime = LocalTime.of(8, 0);
        LocalTime endTime = LocalTime.NOON;
        CriteriaBuilder criteriaBuilder = mock(CriteriaBuilder.class);
        Root<DoctorSchedule> root = mock(Root.class, RETURNS_DEEP_STUBS);
        Specification<DoctorSchedule> specification = DoctorScheduleSpecifications.overlapping(
                2L, DayOfWeek.MONDAY, effectiveFrom, null, startTime, endTime, null);

        specification.toPredicate(root, null, criteriaBuilder);

        verify(criteriaBuilder, never()).lessThanOrEqualTo(any(), any(LocalDate.class));
        verify(criteriaBuilder, never()).notEqual(any(), any());
        verify(root, never()).get("effectiveFrom");
        verify(root, never()).get("id");
        ArgumentCaptor<Predicate[]> predicates = ArgumentCaptor.forClass(Predicate[].class);
        verify(criteriaBuilder).and(predicates.capture());
        assertEquals(6, predicates.getValue().length);
    }
}
