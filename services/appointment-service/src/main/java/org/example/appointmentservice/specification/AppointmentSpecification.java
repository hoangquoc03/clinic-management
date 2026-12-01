package org.example.appointmentservice.specification;

import jakarta.persistence.criteria.Predicate;
import org.example.appointmentservice.entity.Appointment;
import org.example.appointmentservice.enums.AppointmentStatus;
import org.example.appointmentservice.enums.AppointmentType;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public final class AppointmentSpecification {
    private AppointmentSpecification() {}

    public static Specification<Appointment> search(Long patientId, Long doctorId, AppointmentStatus status,
                                                      AppointmentType appointmentType, LocalDate appointmentDate,
                                                      LocalDate startDate, LocalDate endDate, String keyword,
                                                      LocalDateTime createdFrom, LocalDateTime createdTo) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.isNull(root.get("deletedAt")));

            if (patientId != null) predicates.add(cb.equal(root.get("patientId"), patientId));
            if (doctorId != null) predicates.add(cb.equal(root.get("doctorId"), doctorId));
            if (status != null) predicates.add(cb.equal(root.get("status"), status));
            if (appointmentType != null) predicates.add(cb.equal(root.get("appointmentType"), appointmentType));
            if (appointmentDate != null) predicates.add(cb.equal(root.get("appointmentDate"), appointmentDate));
            if (startDate != null) predicates.add(cb.greaterThanOrEqualTo(root.get("appointmentDate"), startDate));
            if (endDate != null) predicates.add(cb.lessThanOrEqualTo(root.get("appointmentDate"), endDate));
            if (createdFrom != null) predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), createdFrom));
            if (createdTo != null) predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), createdTo));

            if (keyword != null && !keyword.isBlank()) {
                String pattern = "%" + keyword.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("appointmentCode")), pattern),
                        cb.like(cb.lower(root.get("patientName")), pattern),
                        cb.like(cb.lower(root.get("patientCode")), pattern),
                        cb.like(cb.lower(root.get("doctorName")), pattern)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
