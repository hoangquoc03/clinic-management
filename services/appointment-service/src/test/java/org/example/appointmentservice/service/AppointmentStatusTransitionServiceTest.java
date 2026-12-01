package org.example.appointmentservice.service;

import org.example.appointmentservice.enums.AppointmentStatus;
import org.example.appointmentservice.exception.BusinessException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AppointmentStatusTransitionServiceTest {
    private final AppointmentStatusTransitionService transitionService =
            new AppointmentStatusTransitionService();

    @Test
    void allowsDefinedLifecycleTransitions() {
        assertDoesNotThrow(() ->
                transitionService.validate(AppointmentStatus.PENDING, AppointmentStatus.CONFIRMED));
        assertDoesNotThrow(() ->
                transitionService.validate(AppointmentStatus.CONFIRMED, AppointmentStatus.CHECKED_IN));
        assertDoesNotThrow(() ->
                transitionService.validate(AppointmentStatus.CHECKED_IN, AppointmentStatus.IN_PROGRESS));
        assertDoesNotThrow(() ->
                transitionService.validate(AppointmentStatus.IN_PROGRESS, AppointmentStatus.COMPLETED));
    }

    @Test
    void rejectsTerminalAndReverseTransitions() {
        assertThrows(BusinessException.class, () ->
                transitionService.validate(AppointmentStatus.COMPLETED, AppointmentStatus.CANCELLED));
        assertThrows(BusinessException.class, () ->
                transitionService.validate(AppointmentStatus.CANCELLED, AppointmentStatus.CONFIRMED));
        assertThrows(BusinessException.class, () ->
                transitionService.validate(AppointmentStatus.REJECTED, AppointmentStatus.CONFIRMED));
    }
}
