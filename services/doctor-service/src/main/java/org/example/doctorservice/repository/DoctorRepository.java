package org.example.doctorservice.repository;

import org.example.doctorservice.domain.entity.Doctor;
import org.example.doctorservice.domain.enums.DoctorStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface DoctorRepository extends JpaRepository<Doctor, Long>, JpaSpecificationExecutor<Doctor> {

    boolean existsByDoctorCodeIgnoreCase(String doctorCode);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByDoctorCodeIgnoreCaseAndIdNot(String doctorCode, Long id);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    Optional<Doctor> findByIdAndStatusNot(Long id, DoctorStatus status);
}
