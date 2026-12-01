package org.example.doctorservice;

import org.example.doctorservice.domain.entity.Doctor;
import org.example.doctorservice.domain.enums.DoctorStatus;
import org.example.doctorservice.repository.DoctorSpecifications;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DoctorSpecificationsTest {

    @Mock
    private Root<Doctor> root;

    @Mock
    private CriteriaQuery<?> query;

    @Mock
    private CriteriaBuilder criteriaBuilder;

    @Mock
    private Path<DoctorStatus> statusPath;

    @Mock
    private Path<String> fullNamePath;

    @Mock
    private Path<String> specialtyPath;

    @Mock
    private Expression<String> fullNameLower;

    @Mock
    private Expression<String> specialtyLower;

    @Mock
    private Predicate deletedPredicate;

    @Mock
    private Predicate namePredicate;

    @Mock
    private Predicate specialtyPredicate;

    @Mock
    private Predicate statusPredicate;

    @Mock
    private Predicate combinedPredicate;

    @BeforeEach
    void setUp() {
        when(root.<DoctorStatus>get("status")).thenReturn(statusPath);
        when(criteriaBuilder.notEqual(statusPath, DoctorStatus.DELETED)).thenReturn(deletedPredicate);
        when(criteriaBuilder.and(any(Predicate[].class))).thenReturn(combinedPredicate);
    }

    @Test
    void searchWithoutFiltersOnlyExcludesSoftDeletedDoctors() {
        apply(null, null, null);

        assertPredicateCount(1);
        verify(root, never()).get("fullName");
        verify(root, never()).get("specialty");
        verify(criteriaBuilder, never()).equal(statusPath, DoctorStatus.ACTIVE);
    }

    @Test
    void searchFiltersByNameCaseInsensitively() {
        when(root.<String>get("fullName")).thenReturn(fullNamePath);
        when(criteriaBuilder.lower(fullNamePath)).thenReturn(fullNameLower);
        when(criteriaBuilder.like(fullNameLower, "%alice%")).thenReturn(namePredicate);

        apply(" Alice ", null, null);

        assertPredicateCount(2);
        verify(criteriaBuilder).like(fullNameLower, "%alice%");
        verify(root, never()).get("specialty");
    }

    @Test
    void searchFiltersBySpecialtyCaseInsensitively() {
        when(root.<String>get("specialty")).thenReturn(specialtyPath);
        when(criteriaBuilder.lower(specialtyPath)).thenReturn(specialtyLower);
        when(criteriaBuilder.like(specialtyLower, "%cardiology%")).thenReturn(specialtyPredicate);

        apply(null, " CARDIOLOGY ", null);

        assertPredicateCount(2);
        verify(criteriaBuilder).like(specialtyLower, "%cardiology%");
        verify(root, never()).get("fullName");
    }

    @Test
    void searchFiltersByStatus() {
        when(criteriaBuilder.equal(statusPath, DoctorStatus.ACTIVE)).thenReturn(statusPredicate);

        apply(null, null, DoctorStatus.ACTIVE);

        assertPredicateCount(2);
        verify(criteriaBuilder).equal(statusPath, DoctorStatus.ACTIVE);
        verify(criteriaBuilder).notEqual(statusPath, DoctorStatus.DELETED);
    }

    @Test
    void searchCombinesNameSpecialtyAndStatusFilters() {
        when(root.<String>get("fullName")).thenReturn(fullNamePath);
        when(root.<String>get("specialty")).thenReturn(specialtyPath);
        when(criteriaBuilder.lower(fullNamePath)).thenReturn(fullNameLower);
        when(criteriaBuilder.lower(specialtyPath)).thenReturn(specialtyLower);
        when(criteriaBuilder.like(fullNameLower, "%alice%")).thenReturn(namePredicate);
        when(criteriaBuilder.like(specialtyLower, "%cardiology%")).thenReturn(specialtyPredicate);
        when(criteriaBuilder.equal(statusPath, DoctorStatus.ACTIVE)).thenReturn(statusPredicate);

        apply("Alice", "Cardiology", DoctorStatus.ACTIVE);

        assertPredicateCount(4);
        verify(criteriaBuilder).notEqual(statusPath, DoctorStatus.DELETED);
        verify(criteriaBuilder).like(fullNameLower, "%alice%");
        verify(criteriaBuilder).like(specialtyLower, "%cardiology%");
        verify(criteriaBuilder).equal(statusPath, DoctorStatus.ACTIVE);
    }

    private void apply(String name, String specialty, DoctorStatus status) {
        DoctorSpecifications.search(name, specialty, status).toPredicate(root, query, criteriaBuilder);
    }

    private void assertPredicateCount(int expectedCount) {
        ArgumentCaptor<Predicate[]> predicates = ArgumentCaptor.forClass(Predicate[].class);
        verify(criteriaBuilder).and(predicates.capture());
        assertEquals(expectedCount, predicates.getValue().length);
    }
}
