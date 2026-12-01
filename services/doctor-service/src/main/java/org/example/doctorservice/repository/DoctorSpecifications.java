package org.example.doctorservice.repository;

import org.example.doctorservice.domain.entity.Doctor;
import org.example.doctorservice.domain.enums.DoctorStatus;
import org.springframework.data.jpa.domain.Specification;

import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class DoctorSpecifications {

    private DoctorSpecifications() {
    }

    public static Specification<Doctor> search(String name, String specialty, DoctorStatus status) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(criteriaBuilder.notEqual(
                    root.<DoctorStatus>get("status"), DoctorStatus.DELETED));

            if (name != null && !name.isBlank()) {
                predicates.add(criteriaBuilder.like(
                        criteriaBuilder.lower(root.<String>get("fullName")),
                        containsPattern(name)));
            }
            if (specialty != null && !specialty.isBlank()) {
                predicates.add(criteriaBuilder.like(
                        criteriaBuilder.lower(root.<String>get("specialty")),
                        containsPattern(specialty)));
            }
            if (status != null) {
                predicates.add(criteriaBuilder.equal(root.<DoctorStatus>get("status"), status));
            }

            return criteriaBuilder.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static String containsPattern(String value) {
        return "%" + value.trim().toLowerCase(Locale.ROOT) + "%";
    }
}
