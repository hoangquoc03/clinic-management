package org.example.patientservice;

import org.example.patientservice.dto.PatientResponse;
import org.example.patientservice.entity.Patient;
import org.example.patientservice.enums.PatientStatus;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PatientApiIntegrationTest extends PatientApiIntegrationSupport {
    @Test
    void createPersistsPatientAndGeneratesBusinessCodeWithOptionalFieldsOmitted() throws Exception {
        String request = """
                {
                  "fullName": "Synthetic Optional",
                  "phoneNumber": "+10000000011",
                  "gender": "OTHER",
                  "dateOfBirth": "1988-03-04"
                }
                """;

        MvcResult result = mockMvc.perform(jsonBody(
                        org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                                .post("/api/v1/patients"), request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.patientCode").value(org.hamcrest.Matchers.startsWith("PAT-")))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.email").doesNotExist())
                .andExpect(jsonPath("$.bloodGroup").doesNotExist())
                .andReturn();

        PatientResponse response = JSON_MAPPER.readValue(
                result.getResponse().getContentAsString(), PatientResponse.class);
        Patient stored = patientRepository.findById(response.id()).orElseThrow();
        assertEquals(response.patientCode(), stored.getPatientCode());
        assertEquals(PatientStatus.ACTIVE, stored.getStatus());
        assertNotNull(stored.getCreatedAt());
        assertNotNull(stored.getUpdatedAt());
        assertNull(stored.getDeletedAt());
    }

    @Test
    void getByIdAndCodeReturnPersistedPatientAndUnknownValuesReturnNotFound() throws Exception {
        PatientResponse created = createPatient(VALID_PATIENT_JSON);

        mockMvc.perform(get("/api/v1/patients/{id}", created.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(created.id()))
                .andExpect(jsonPath("$.patientCode").value(created.patientCode()))
                .andExpect(jsonPath("$.fullName").value("Synthetic Patient"))
                .andExpect(jsonPath("$.dateOfBirth").doesNotExist())
                .andExpect(jsonPath("$.address").doesNotExist())
                .andExpect(jsonPath("$.bloodGroup").doesNotExist())
                .andExpect(jsonPath("$.allergies").doesNotExist())
                .andExpect(jsonPath("$.medicalNotes").doesNotExist())
                .andExpect(jsonPath("$.emergencyContactName").doesNotExist())
                .andExpect(jsonPath("$.emergencyContactPhone").doesNotExist())
                .andExpect(jsonPath("$.insuranceProvider").doesNotExist())
                .andExpect(jsonPath("$.insuranceNumber").doesNotExist());

        mockMvc.perform(get("/api/v1/patients/internal/{id}/appointment", created.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(created.id()))
                .andExpect(jsonPath("$.patientCode").exists())
                .andExpect(jsonPath("$.fullName").exists())
                .andExpect(jsonPath("$.email").exists())
                .andExpect(jsonPath("$.phoneNumber").exists())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.allergies").doesNotExist())
                .andExpect(jsonPath("$.medicalNotes").doesNotExist())
                .andExpect(jsonPath("$.insuranceNumber").doesNotExist());

        mockMvc.perform(get("/api/v1/patients/internal/{id}/confirmation", created.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(created.id()))
                .andExpect(jsonPath("$.fullName").exists())
                .andExpect(jsonPath("$.email").exists())
                .andExpect(jsonPath("$.phoneNumber").exists())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.patientCode").doesNotExist())
                .andExpect(jsonPath("$.allergies").doesNotExist())
                .andExpect(jsonPath("$.medicalNotes").doesNotExist());

        mockMvc.perform(get("/api/v1/patients/code/{patientCode}", created.patientCode()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(created.id()))
                .andExpect(jsonPath("$.patientCode").value(created.patientCode()));

        mockMvc.perform(get("/api/v1/patients/{id}", Long.MAX_VALUE))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
        mockMvc.perform(get("/api/v1/patients/code/{patientCode}", "PAT-NOT-FOUND"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void updateChangesEditableFieldsButPreservesSystemManagedValues() throws Exception {
        PatientResponse created = createPatient(VALID_PATIENT_JSON);
        PatientResponse persistedBeforeUpdate = JSON_MAPPER.readValue(
                mockMvc.perform(get("/api/v1/patients/{id}", created.id()))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString(),
                PatientResponse.class);
        String update = patientJson(
                "Synthetic Updated", "updated.patient@example.test", "+10000000021",
                "MALE", "1987-07-08", "A_POSITIVE");

        MvcResult result = mockMvc.perform(put("/api/v1/patients/{id}", created.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(update))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(created.id()))
                .andExpect(jsonPath("$.patientCode").value(created.patientCode()))
                .andExpect(jsonPath("$.fullName").value("Synthetic Updated"))
                .andExpect(jsonPath("$.phoneNumber").value("+10000000021"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andReturn();

        PatientResponse updated = JSON_MAPPER.readValue(
                result.getResponse().getContentAsString(), PatientResponse.class);
        String protectedFields = update.substring(0, update.lastIndexOf('}'))
                + ",\"id\":999,\"patientCode\":\"PAT-CLIENT-CODE\",\"createdAt\":\"2000-01-01T00:00:00\","
                + "\"updatedAt\":\"2000-01-01T00:00:00\",\"deletedAt\":\"2000-01-01T00:00:00\"}";
        MvcResult protectedResult = mockMvc.perform(put("/api/v1/patients/{id}", created.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(protectedFields))
                .andReturn();
        assertTrue(protectedResult.getResponse().getStatus() == 200
                        || protectedResult.getResponse().getStatus() == 400);

        PatientResponse afterProtectedUpdate = JSON_MAPPER.readValue(
                mockMvc.perform(get("/api/v1/patients/{id}", created.id()))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString(),
                PatientResponse.class);
        assertEquals(created.id(), afterProtectedUpdate.id());
        assertEquals(created.patientCode(), afterProtectedUpdate.patientCode());
    }

    @Test
    void lifecycleFlowCoversStatusTransitionsSoftDeleteSearchAndRepeatedDelete() throws Exception {
        PatientResponse patientA = createPatient(patientJson(
                "Synthetic Alpha", "alpha@example.test", "+10000000031",
                "FEMALE", "1991-04-05", "O_POSITIVE"));
        PatientResponse patientB = createPatient(patientJson(
                "Synthetic Beta", "beta@example.test", "+10000000032",
                "MALE", "1992-06-07", "A_NEGATIVE"));

        mockMvc.perform(get("/api/v1/patients/{id}", patientA.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(patientA.id()));
        mockMvc.perform(get("/api/v1/patients/code/{patientCode}", patientA.patientCode()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.patientCode").value(patientA.patientCode()));

        String update = patientJson(
                "Synthetic Alpha Updated", "alpha.updated@example.test", "+10000000033",
                "FEMALE", "1991-04-05", "O_POSITIVE");
        mockMvc.perform(put("/api/v1/patients/{id}", patientA.id())
                        .contentType(MediaType.APPLICATION_JSON).content(update))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.patientCode").value(patientA.patientCode()))
                .andExpect(jsonPath("$.fullName").value("Synthetic Alpha Updated"));

        mockMvc.perform(patch("/api/v1/patients/{id}/status", patientA.id())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"INACTIVE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INACTIVE"));
        mockMvc.perform(patch("/api/v1/patients/{id}/status", patientA.id())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"ACTIVE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
        mockMvc.perform(patch("/api/v1/patients/{id}/status", patientA.id())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"DELETED\"}"))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/v1/patients")
                        .param("keyword", "Synthetic")
                        .param("page", "0").param("size", "1")
                        .param("sortBy", "fullName").param("sortDirection", "ASC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.totalElements").value(2));

        mockMvc.perform(delete("/api/v1/patients/{id}", patientA.id()))
                .andExpect(status().isNoContent());
        Patient deleted = patientRepository.findById(patientA.id()).orElseThrow();
        assertEquals(PatientStatus.DELETED, deleted.getStatus());
        assertNotNull(deleted.getDeletedAt());

        mockMvc.perform(get("/api/v1/patients"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(patientB.id()));
        mockMvc.perform(get("/api/v1/patients/{id}", patientA.id()))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/patients/code/{patientCode}", patientA.patientCode()))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/v1/patients/{id}", patientA.id()))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/patients/{id}", patientB.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(patientB.id()));
    }

    @Test
    void updateStatusAndDeleteReturnNotFoundForUnknownIds() throws Exception {
        mockMvc.perform(put("/api/v1/patients/{id}", Long.MAX_VALUE)
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_PATIENT_JSON))
                .andExpect(status().isNotFound());
        mockMvc.perform(patch("/api/v1/patients/{id}/status", Long.MAX_VALUE)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"ACTIVE\"}"))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/v1/patients/{id}", Long.MAX_VALUE))
                .andExpect(status().isNotFound());
    }
}
