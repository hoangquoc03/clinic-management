package org.example.appointmentservice.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.example.appointmentservice.integration.doctor.DoctorAvailabilityResponse;
import org.example.appointmentservice.integration.doctor.DoctorResponse;
import org.example.appointmentservice.integration.doctor.DoctorServiceClient;
import org.example.appointmentservice.integration.patient.PatientResponse;
import org.example.appointmentservice.integration.patient.PatientServiceClient;
import org.example.appointmentservice.exception.ExternalServiceException;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class AppointmentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PatientServiceClient patientServiceClient;

    @MockitoBean
    private DoctorServiceClient doctorServiceClient;

    @Test
    void createsAppointmentAndReturnsCreated() throws Exception {
        when(patientServiceClient.getPatient(anyLong())).thenReturn(
                new PatientResponse(100L, "PAT-100", "Test Patient", "patient@example.com", "0900000000", "ACTIVE"));
        when(doctorServiceClient.getDoctor(anyLong())).thenReturn(
                new DoctorResponse(200L, "Test Doctor", "Test Doctor", "General", "ACTIVE"));
        when(doctorServiceClient.getAvailability(anyLong(), any(), any())).thenReturn(
                new DoctorAvailabilityResponse(true, List.of(), List.of(), List.of()));

        mockMvc.perform(post("/api/v1/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "patientId": 100,
                                  "doctorId": 200,
                                  "appointmentDate": "2099-12-01",
                                  "startTime": "09:00:00",
                                  "endTime": "09:30:00",
                                  "durationMinutes": 30,
                                  "appointmentType": "GENERAL",
                                  "reasonForVisit": "Routine examination"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.appointmentCode").value(org.hamcrest.Matchers.startsWith("APT-")))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void rejectsInvalidRequest() throws Exception {
        mockMvc.perform(post("/api/v1/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "patientId": 100,
                                  "doctorId": 200,
                                  "appointmentDate": "2099-12-01",
                                  "startTime": "10:00:00",
                                  "endTime": "09:30:00",
                                  "appointmentType": "GENERAL",
                                  "reasonForVisit": " "
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors").exists());
    }

    @Test
    void returnsNotFoundForUnknownAppointment() throws Exception {
        mockMvc.perform(get("/api/v1/appointments/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.stackTrace").doesNotExist());
    }

    @Test
    void retryWithSameIdempotencyKeyReturnsSameAppointment() throws Exception {
        when(patientServiceClient.getPatient(anyLong())).thenReturn(
                new PatientResponse(101L, "PAT-101", "Retry Patient", "retry@example.com", "0900000101", "ACTIVE"));
        when(doctorServiceClient.getDoctor(anyLong())).thenReturn(
                new DoctorResponse(201L, "Retry Doctor", "Retry Doctor", "General", "ACTIVE"));
        when(doctorServiceClient.getAvailability(anyLong(), any(), any())).thenReturn(
                new DoctorAvailabilityResponse(true, List.of(), List.of(), List.of()));

        String body = """
                {
                  "patientId": 101,
                  "doctorId": 201,
                  "appointmentDate": "2099-12-02",
                  "startTime": "11:00:00",
                  "endTime": "11:30:00",
                  "durationMinutes": 30,
                  "appointmentType": "GENERAL",
                  "reasonForVisit": "Retry test"
                }
                """;

        var first = mockMvc.perform(post("/api/v1/appointments")
                        .header("Idempotency-Key", "retry-key-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        var second = mockMvc.perform(post("/api/v1/appointments")
                        .header("Idempotency-Key", "retry-key-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        java.util.regex.Matcher firstCode = java.util.regex.Pattern
                .compile("\"appointmentCode\":\"([^\"]+)\"")
                .matcher(first.getResponse().getContentAsString());
        java.util.regex.Matcher secondCode = java.util.regex.Pattern
                .compile("\"appointmentCode\":\"([^\"]+)\"")
                .matcher(second.getResponse().getContentAsString());
        org.junit.jupiter.api.Assertions.assertTrue(firstCode.find());
        org.junit.jupiter.api.Assertions.assertTrue(secondCode.find());
        org.junit.jupiter.api.Assertions.assertEquals(firstCode.group(1), secondCode.group(1));
    }

    @Test
    void externalPatientFailureReturnsBadGateway() throws Exception {
        when(patientServiceClient.getPatient(anyLong()))
                .thenThrow(new ExternalServiceException("Patient Service is unavailable"));

        mockMvc.perform(post("/api/v1/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "patientId": 102,
                                  "doctorId": 202,
                                  "appointmentDate": "2099-12-03",
                                  "startTime": "12:00:00",
                                  "endTime": "12:30:00",
                                  "durationMinutes": 30,
                                  "appointmentType": "GENERAL",
                                  "reasonForVisit": "External failure test"
                                }
                                """))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.status").value(502));
    }
}
