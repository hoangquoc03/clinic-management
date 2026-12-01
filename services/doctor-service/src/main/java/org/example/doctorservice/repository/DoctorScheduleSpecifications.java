package org.example.doctorservice.repository;

import org.example.doctorservice.domain.entity.DoctorSchedule;
import org.example.doctorservice.domain.enums.ScheduleStatus;
import org.springframework.data.jpa.domain.Specification;

import jakarta.persistence.criteria.Predicate;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public final class DoctorScheduleSpecifications {

    private DoctorScheduleSpecifications() {
    }

    public static Specification<DoctorSchedule> overlapping(
            Long doctorId,
            DayOfWeek dayOfWeek,
            LocalDate effectiveFrom,
            LocalDate effectiveTo,
            LocalTime startTime,
            LocalTime endTime,
            Long excludeId) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(criteriaBuilder.equal(root.get("doctor").get("id"), doctorId));
            predicates.add(criteriaBuilder.equal(root.get("dayOfWeek"), dayOfWeek));
            predicates.add(criteriaBuilder.equal(root.get("status"), ScheduleStatus.ACTIVE));

            if (effectiveTo != null) {
                predicates.add(criteriaBuilder.lessThanOrEqualTo(
                        root.<LocalDate>get("effectiveFrom"), effectiveTo));
            }
            predicates.add(criteriaBuilder.or(
                    criteriaBuilder.isNull(root.<LocalDate>get("effectiveTo")),
                    criteriaBuilder.greaterThanOrEqualTo(
                            root.<LocalDate>get("effectiveTo"), effectiveFrom)));
            predicates.add(criteriaBuilder.lessThan(root.<LocalTime>get("startTime"), endTime));
            predicates.add(criteriaBuilder.greaterThan(root.<LocalTime>get("endTime"), startTime));

            if (excludeId != null) {
                predicates.add(criteriaBuilder.notEqual(root.<Long>get("id"), excludeId));
            }

            return criteriaBuilder.and(predicates.toArray(Predicate[]::new));
        };
    }
}
