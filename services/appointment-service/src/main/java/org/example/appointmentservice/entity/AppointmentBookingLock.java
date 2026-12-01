package org.example.appointmentservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

import java.time.LocalDate;

@Entity
@Table(
        name = "appointment_booking_locks",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_booking_lock_doctor_date",
                columnNames = {"doctor_id", "appointment_date"}
        )
)
public class AppointmentBookingLock {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "doctor_id", nullable = false)
    private Long doctorId;

    @Column(name = "appointment_date", nullable = false)
    private LocalDate appointmentDate;

    @Version
    private Long version;

    public AppointmentBookingLock() {}

    public AppointmentBookingLock(Long doctorId, LocalDate appointmentDate) {
        this.doctorId = doctorId;
        this.appointmentDate = appointmentDate;
    }

    public Long getId() { return id; }
    public Long getDoctorId() { return doctorId; }
    public LocalDate getAppointmentDate() { return appointmentDate; }
}
