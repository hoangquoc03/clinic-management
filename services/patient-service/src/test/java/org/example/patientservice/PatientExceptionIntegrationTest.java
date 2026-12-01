package org.example.patientservice;

import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PatientExceptionIntegrationTest extends PatientApiIntegrationSupport {
    @Test
    void unknownEndpointReturnsStructuredNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/unknown-resource"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.path").value("/api/v1/unknown-resource"))
                .andExpect(jsonPath("$.validationErrors").isEmpty());
    }

    @Test
    void unsupportedMethodReturnsStructuredMethodNotAllowed() throws Exception {
        mockMvc.perform(patch("/api/v1/patients"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.error").value("Method Not Allowed"))
                .andExpect(jsonPath("$.validationErrors").isEmpty());
    }
}
