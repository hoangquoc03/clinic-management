package org.example.appointmentservice.repository;

import org.example.appointmentservice.entity.Appointment;
import org.example.appointmentservice.enums.AppointmentStatus;
import org.example.appointmentservice.enums.AppointmentType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class AppointmentRepositoryTest {

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Test
    void persistsAppointmentWithUniqueCodeAndVersion() {
        Appointment appointment = new Appointment();
        appointment.setAppointmentCode("APT-TEST-001");
        appointment.setPatientId(10L);
        appointment.setDoctorId(20L);
        appointment.setAppointmentDate(LocalDate.now().plusDays(1));
        appointment.setStartTime(LocalTime.of(9, 0));
        appointment.setEndTime(LocalTime.of(9, 30));
        appointment.setStartDateTime(LocalDateTime.now().plusDays(1).withHour(9).withMinute(0).withSecond(0).withNano(0));
        appointment.setEndDateTime(LocalDateTime.now().plusDays(1).withHour(9).withMinute(30).withSecond(0).withNano(0));
        appointment.setDurationMinutes(30);
        appointment.setAppointmentType(AppointmentType.GENERAL);
        appointment.setReasonForVisit("Annual checkup");
        appointment.setStatus(AppointmentStatus.PENDING);

        Appointment saved = appointmentRepository.saveAndFlush(appointment);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getVersion()).isEqualTo(0L);
        assertThat(appointmentRepository.findByAppointmentCodeAndDeletedAtIsNull("APT-TEST-001"))
                .isPresent();
    }
}
