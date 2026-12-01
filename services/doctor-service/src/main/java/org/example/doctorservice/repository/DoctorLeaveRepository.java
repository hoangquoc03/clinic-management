package org.example.doctorservice.repository;

import org.example.doctorservice.domain.entity.DoctorLeave;
import org.example.doctorservice.domain.enums.LeaveStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface DoctorLeaveRepository extends JpaRepository<DoctorLeave, Long> {

    List<DoctorLeave> findByDoctorIdOrderByStartDateTimeDesc(Long doctorId);

    Optional<DoctorLeave> findByIdAndDoctorId(Long id, Long doctorId);

    @Query("""
            select count(l) > 0 from DoctorLeave l
            where l.doctor.id = :doctorId
              and l.status = :activeStatus
              and l.startDateTime < :endDateTime
              and l.endDateTime > :startDateTime
              and (:excludeId is null or l.id <> :excludeId)
            """)
    boolean hasOverlappingActiveLeave(
            @Param("doctorId") Long doctorId,
            @Param("startDateTime") LocalDateTime startDateTime,
            @Param("endDateTime") LocalDateTime endDateTime,
            @Param("excludeId") Long excludeId,
            @Param("activeStatus") LeaveStatus activeStatus);

    @Query("""
            select count(l) > 0 from DoctorLeave l
            where l.doctor.id = :doctorId
              and l.status = :activeStatus
              and l.startDateTime <= :at
              and l.endDateTime > :at
            """)
    boolean isOnActiveLeave(
            @Param("doctorId") Long doctorId,
            @Param("at") LocalDateTime at,
            @Param("activeStatus") LeaveStatus activeStatus);

    List<DoctorLeave> findByDoctorIdAndStatusAndStartDateTimeLessThanAndEndDateTimeGreaterThan(
            Long doctorId,
            LeaveStatus status,
            LocalDateTime endDateTime,
            LocalDateTime startDateTime);
}
