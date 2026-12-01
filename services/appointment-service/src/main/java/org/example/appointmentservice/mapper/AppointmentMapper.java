package org.example.appointmentservice.mapper;

import org.example.appointmentservice.dto.response.AppointmentResponse;
import org.example.appointmentservice.entity.Appointment;
import org.springframework.stereotype.Component;

@Component
public class AppointmentMapper {
    public AppointmentResponse toResponse(Appointment appointment) {
        return new AppointmentResponse(
                appointment.getId(),
                appointment.getAppointmentCode(),
                appointment.getPatientId(),
                appointment.getPatientCode(),
                appointment.getPatientName(),
                appointment.getPatientPhone(),
                appointment.getPatientEmail(),
                appointment.getDoctorId(),
                appointment.getDoctorName(),
                appointment.getDoctorSpecialty(),
                appointment.getAppointmentDate(),
                appointment.getStartTime(),
                appointment.getEndTime(),
                appointment.getDurationMinutes(),
                appointment.getAppointmentType(),
                appointment.getReasonForVisit(),
                appointment.getSymptoms(),
                appointment.getNotes(),
                appointment.getStatus(),
                appointment.getCancellationReason(),
                appointment.getCancelledAt(),
                appointment.getConfirmedAt(),
                appointment.getCheckedInAt(),
                appointment.getCompletedAt(),
                appointment.getNoShowAt(),
                appointment.getCreatedAt(),
                appointment.getUpdatedAt()
        );
    }
}
