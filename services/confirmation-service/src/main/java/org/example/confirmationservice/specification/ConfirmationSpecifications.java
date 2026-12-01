package org.example.confirmationservice.specification;

import jakarta.persistence.criteria.Predicate;
import org.example.confirmationservice.domain.entity.Confirmation;
import org.example.confirmationservice.dto.request.ConfirmationSearchRequest;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public final class ConfirmationSpecifications {
    private ConfirmationSpecifications() {}

    public static Specification<Confirmation> from(ConfirmationSearchRequest request) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (request.status() != null) {
                predicates.add(builder.equal(root.get("status"), request.status()));
            }
            if (request.deliveryStatus() != null) {
                predicates.add(builder.equal(root.get("deliveryStatus"), request.deliveryStatus()));
            }
            if (request.channel() != null) {
                predicates.add(builder.equal(root.get("channel"), request.channel()));
            }
            if (request.appointmentId() != null) {
                predicates.add(builder.equal(root.get("appointmentId"), request.appointmentId()));
            }
            if (request.patientId() != null) {
                predicates.add(builder.equal(root.get("patientId"), request.patientId()));
            }
            if (request.confirmationCode() != null && !request.confirmationCode().isBlank()) {
                predicates.add(builder.like(builder.lower(root.get("confirmationCode")),
                        "%" + request.confirmationCode().trim().toLowerCase() + "%"));
            }
            if (request.startDate() != null) {
                predicates.add(builder.greaterThanOrEqualTo(root.get("createdAt"), request.startDate()));
            }
            if (request.endDate() != null) {
                predicates.add(builder.lessThanOrEqualTo(root.get("createdAt"), request.endDate()));
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }
}
