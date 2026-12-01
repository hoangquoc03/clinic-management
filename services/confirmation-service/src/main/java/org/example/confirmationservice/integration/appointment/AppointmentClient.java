package org.example.confirmationservice.integration.appointment;

public interface AppointmentClient {
    AppointmentDetails getAppointment(Long appointmentId);
}
