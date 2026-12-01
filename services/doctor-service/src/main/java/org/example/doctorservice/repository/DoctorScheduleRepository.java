package org.example.doctorservice.repository;

import org.example.doctorservice.domain.entity.DoctorSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface DoctorScheduleRepository extends JpaRepository<DoctorSchedule, Long>,
        JpaSpecificationExecutor<DoctorSchedule> {

    List<DoctorSchedule> findByDoctorIdOrderByDayOfWeekAscStartTimeAsc(Long doctorId);
}
