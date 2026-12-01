package org.example.patientservice;

import org.example.patientservice.dto.PatientResponse;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PatientSearchIntegrationTest extends PatientApiIntegrationSupport {
    @Test
    void defaultSearchAndKeywordSearchCoverNameCodeEmailAndPhone() throws Exception {
        PatientResponse alpha = createPatient(patientJson(
                "Synthetic Alpha", "alpha.search@example.test", "+10000000061",
                "FEMALE", "1980-01-01", "O_POSITIVE"));
        createPatient(patientJson(
                "Synthetic Beta", "beta.search@example.test", "+10000000062",
                "MALE", "1990-01-01", "A_NEGATIVE"));

        mockMvc.perform(get("/api/v1/patients"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.number").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(2));

        assertKeywordResult("Alpha", alpha.id());
        assertKeywordResult("alpha.search", alpha.id());
        assertKeywordResult("10000000061", alpha.id());
        assertKeywordResult(alpha.patientCode().substring(4), alpha.id());
    }

    @Test
    void filtersByPatientCodeEmailPhoneGenderStatusBloodGroupAndBirthRange() throws Exception {
        PatientResponse target = createPatient(patientJson(
                "Synthetic Target", "target.search@example.test", "+10000000071",
                "FEMALE", "1984-05-06", "B_POSITIVE"));
        PatientResponse inactive = createPatient(patientJson(
                "Synthetic Inactive", "inactive.search@example.test", "+10000000072",
                "MALE", "1994-05-06", "A_NEGATIVE"));
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .patch("/api/v1/patients/{id}/status", inactive.id())
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"INACTIVE\"}"))
                .andExpect(status().isOk());

        assertFilterResult("patientCode", target.patientCode().substring(4), target.id());
        assertFilterResult("email", "target.search", target.id());
        assertFilterResult("phoneNumber", "10000000071", target.id());

        mockMvc.perform(get("/api/v1/patients")
                        .param("gender", "FEMALE")
                        .param("status", "ACTIVE")
                        .param("bloodGroup", "B_POSITIVE")
                        .param("dateOfBirthFrom", "1980-01-01")
                        .param("dateOfBirthTo", "1990-01-01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(target.id()));

        mockMvc.perform(get("/api/v1/patients")
                        .param("status", "INACTIVE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(inactive.id()));
    }

    @Test
    void paginationSortingAndDeletedPatientExclusionAreApplied() throws Exception {
        PatientResponse charlie = createPatient(patientJson(
                "Synthetic Charlie", "charlie.search@example.test", "+10000000081",
                "OTHER", "1988-01-01", "O_NEGATIVE"));
        PatientResponse alpha = createPatient(patientJson(
                "Synthetic Alpha", "alpha.page@example.test", "+10000000082",
                "FEMALE", "1989-01-01", "O_POSITIVE"));
        PatientResponse bravo = createPatient(patientJson(
                "Synthetic Bravo", "bravo.search@example.test", "+10000000083",
                "MALE", "1990-01-01", "B_POSITIVE"));

        mockMvc.perform(get("/api/v1/patients")
                        .param("page", "0").param("size", "1")
                        .param("sortBy", "fullName").param("sortDirection", "ASC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.number").value(0))
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.content[0].id").value(alpha.id()));
        mockMvc.perform(get("/api/v1/patients")
                        .param("page", "1").param("size", "1")
                        .param("sortBy", "fullName").param("sortDirection", "ASC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(bravo.id()));

        mockMvc.perform(delete("/api/v1/patients/{id}", charlie.id()))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/patients"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[?(@.status == 'DELETED')]").isEmpty());
    }

    @Test
    void invalidPaginationSortAndDateRangeReturnBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/patients").param("size", "101"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/patients").param("page", "-1"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/patients").param("sortBy", "allergies"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/patients").param("sortDirection", "SIDEWAYS"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/patients")
                        .param("dateOfBirthFrom", "2000-01-01")
                        .param("dateOfBirthTo", "1990-01-01"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/patients").param("bloodGroup", "NOT_A_GROUP"))
                .andExpect(status().isBadRequest());
    }

    private void assertKeywordResult(String keyword, Long expectedId) throws Exception {
        mockMvc.perform(get("/api/v1/patients").param("keyword", keyword))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(expectedId));
    }

    private void assertFilterResult(String filter, String value, Long expectedId) throws Exception {
        mockMvc.perform(get("/api/v1/patients").param(filter, value))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(expectedId));
    }
}
