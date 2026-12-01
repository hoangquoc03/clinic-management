package org.example.appointmentservice.integration.doctor;

import java.util.List;

public record DoctorAvailabilityResponse(
        Boolean available,
        List<Object> workingHours,
        List<Object> leaves,
        List<Object> timeSlots
) {}
