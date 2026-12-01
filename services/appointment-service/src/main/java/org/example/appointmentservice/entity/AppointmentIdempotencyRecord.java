package org.example.appointmentservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "appointment_idempotency",
        uniqueConstraints = @UniqueConstraint(name = "uk_appointment_idempotency_key", columnNames = "idempotency_key")
)
public class AppointmentIdempotencyRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "idempotency_key", nullable = false, length = 200)
    private String idempotencyKey;

    @Column(name = "request_hash", nullable = false, length = 64)
    private String requestHash;

    @Column(name = "appointment_id", nullable = false)
    private Long appointmentId;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public AppointmentIdempotencyRecord() {}

    public AppointmentIdempotencyRecord(String idempotencyKey, String requestHash,
                                        Long appointmentId, LocalDateTime expiresAt) {
        this.idempotencyKey = idempotencyKey;
        this.requestHash = requestHash;
        this.appointmentId = appointmentId;
        this.expiresAt = expiresAt;
        this.createdAt = LocalDateTime.now();
    }

    public Long getAppointmentId() { return appointmentId; }
    public String getRequestHash() { return requestHash; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
}
