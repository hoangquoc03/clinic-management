package org.example.patientservice.repository;

import org.example.patientservice.entity.Patient;
import org.example.patientservice.enums.BloodGroup;
import org.example.patientservice.enums.Gender;
import org.example.patientservice.enums.PatientStatus;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class PatientSpecifications {
    private PatientSpecifications() {
    }

    public static Specification<Patient> search(
            String keyword,
            String patientCode,
            String email,
            String phoneNumber,
            Gender gender,
            PatientStatus status,
            BloodGroup bloodGroup,
            LocalDate dateOfBirthFrom,
            LocalDate dateOfBirthTo) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(criteriaBuilder.notEqual(root.get("status"), PatientStatus.DELETED));

            if (keyword != null) {
                String pattern = containsPattern(keyword);
                predicates.add(criteriaBuilder.or(
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("fullName")), pattern),
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("patientCode")), pattern),
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("email")), pattern),
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("phoneNumber")), pattern)));
            }
            if (patientCode != null) {
                predicates.add(criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("patientCode")), containsPattern(patientCode)));
            }
            if (email != null) {
                predicates.add(criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("email")), containsPattern(email)));
            }
            if (phoneNumber != null) {
                predicates.add(criteriaBuilder.like(root.get("phoneNumber"), containsPattern(phoneNumber)));
            }
            if (gender != null) {
                predicates.add(criteriaBuilder.equal(root.get("gender"), gender));
            }
            if (status != null) {
                predicates.add(criteriaBuilder.equal(root.get("status"), status));
            }
            if (bloodGroup != null) {
                predicates.add(criteriaBuilder.equal(root.get("bloodGroup"), bloodGroup));
            }
            if (dateOfBirthFrom != null) {
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("dateOfBirth"), dateOfBirthFrom));
            }
            if (dateOfBirthTo != null) {
                predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("dateOfBirth"), dateOfBirthTo));
            }
            return criteriaBuilder.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static String containsPattern(String value) {
        return "%" + value.trim().toLowerCase(Locale.ROOT) + "%";
    }
}
