package org.example.patientservice;

import org.example.patientservice.dto.PatientResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.test.web.servlet.MvcResult;

import java.util.stream.Stream;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PatientValidationIntegrationTest extends PatientApiIntegrationSupport {
    @ParameterizedTest
    @MethodSource("missingRequiredFields")
    void createRejectsMissingRequiredFields(String field, String request) throws Exception {
        mockMvc.perform(post("/api/v1/patients")
                        .contentType(APPLICATION_JSON).content(request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors." + field).exists());
    }

    static Stream<Arguments> missingRequiredFields() {
        return Stream.of(
                Arguments.of("fullName", VALID_PATIENT_JSON.replace(
                        "  \"fullName\": \"Synthetic Patient\",\n", "")),
                Arguments.of("phoneNumber", VALID_PATIENT_JSON.replace(
                        "  \"phoneNumber\": \"+10000000001\",\n", "")),
                Arguments.of("gender", VALID_PATIENT_JSON.replace(
                        "  \"gender\": \"FEMALE\",\n", "")),
                Arguments.of("dateOfBirth", VALID_PATIENT_JSON.replace(
                        "  \"dateOfBirth\": \"1990-01-02\",\n", "")));
    }

    @ParameterizedTest
    @MethodSource("invalidCreateValues")
    void createRejectsInvalidFieldValues(String field, String request) throws Exception {
        mockMvc.perform(post("/api/v1/patients")
                        .contentType(APPLICATION_JSON).content(request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors." + field).exists());
    }

    static Stream<Arguments> invalidCreateValues() {
        return Stream.of(
                Arguments.of("email", VALID_PATIENT_JSON.replace(
                        "synthetic.patient@example.test", "not-an-email")),
                Arguments.of("phoneNumber", VALID_PATIENT_JSON.replace(
                        "+10000000001", "phone-invalid")),
                Arguments.of("dateOfBirth", VALID_PATIENT_JSON.replace(
                        "1990-01-02", "2099-01-02")),
                Arguments.of("gender", VALID_PATIENT_JSON.replace(
                        "\"FEMALE\"", "\"INVALID_GENDER\"")),
                Arguments.of("bloodGroup", VALID_PATIENT_JSON.replace(
                        "\"O_POSITIVE\"", "\"INVALID_BLOOD_GROUP\"")));
    }

    @ParameterizedTest
    @MethodSource("oversizedFieldRequests")
    void createRejectsFieldsExceedingSizeLimits(String field, String request) throws Exception {
        mockMvc.perform(post("/api/v1/patients")
                        .contentType(APPLICATION_JSON).content(request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors." + field).exists());
    }

    static Stream<Arguments> oversizedFieldRequests() {
        return Stream.of(
                Arguments.of("fullName", withOversizedValue("fullName", 151)),
                Arguments.of("email", withOversizedValue("email", 256)),
                Arguments.of("address", withOversizedValue("address", 501)),
                Arguments.of("allergies", withOversizedValue("allergies", 5001)),
                Arguments.of("medicalNotes", withOversizedValue("medicalNotes", 10001)),
                Arguments.of("emergencyContactName", withOversizedValue("emergencyContactName", 151)),
                Arguments.of("insuranceProvider", withOversizedValue("insuranceProvider", 151)),
                Arguments.of("insuranceNumber", withOversizedValue("insuranceNumber", 101)));
    }

    private static String withOversizedValue(String field, int length) {
        String oldValue;
        switch (field) {
            case "fullName":
            case "emergencyContactName":
            case "insuranceProvider":
                oldValue = field.equals("fullName") ? "Synthetic Patient"
                        : field.equals("emergencyContactName") ? "Synthetic Contact" : "Synthetic Insurer";
                break;
            case "email":
                oldValue = "synthetic.patient@example.test";
                break;
            case "address":
                oldValue = "Synthetic test address";
                break;
            case "allergies":
                oldValue = "Synthetic test data";
                break;
            case "medicalNotes":
                oldValue = "Synthetic test data";
                break;
            case "insuranceNumber":
                oldValue = "TEST-INS-001";
                break;
            default:
                throw new IllegalArgumentException("Unsupported test field");
        }
        String oversized = field.equals("email")
                ? "x".repeat(length - "@example.test".length()) + "@example.test"
                : "x".repeat(length);
        return VALID_PATIENT_JSON.replace(oldValue, oversized);
    }

    @Test
    void optionalFieldsMayBeOmittedOrNull() throws Exception {
        String request = """
                {
                  "fullName": "Synthetic Optional",
                  "email": null,
                  "phoneNumber": "+10000000041",
                  "gender": "OTHER",
                  "dateOfBirth": "1980-10-11"
                }
                """;

        mockMvc.perform(post("/api/v1/patients")
                        .contentType(APPLICATION_JSON).content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.bloodGroup").doesNotExist())
                .andExpect(jsonPath("$.allergies").doesNotExist());
    }

    @Test
    void duplicateEmailAndPhoneReturnConflict() throws Exception {
        PatientResponse existing = createPatient(VALID_PATIENT_JSON);
        String duplicateEmail = patientJson(
                "Synthetic Duplicate Email", "synthetic.patient@example.test", "+10000000042",
                "MALE", "1985-01-01", "O_NEGATIVE");
        mockMvc.perform(post("/api/v1/patients")
                        .contentType(APPLICATION_JSON).content(duplicateEmail))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        String duplicatePhone = patientJson(
                "Synthetic Duplicate Phone", "duplicate.phone@example.test", "+10000000001",
                "MALE", "1985-01-01", "O_NEGATIVE");
        mockMvc.perform(post("/api/v1/patients")
                        .contentType(APPLICATION_JSON).content(duplicatePhone))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        mockMvc.perform(get("/api/v1/patients/{id}", existing.id()))
                .andExpect(status().isOk());
    }

    @Test
    void updateRejectsDuplicateEmailOrPhone() throws Exception {
        PatientResponse first = createPatient(VALID_PATIENT_JSON);
        PatientResponse second = createPatient(patientJson(
                "Synthetic Second", "second@example.test", "+10000000051",
                "MALE", "1985-02-02", "A_POSITIVE"));

        String duplicateEmail = patientJson(
                "Synthetic Updated", "second@example.test", "+10000000052",
                "FEMALE", "1990-01-02", "O_POSITIVE");
        mockMvc.perform(put("/api/v1/patients/{id}", first.id())
                        .contentType(APPLICATION_JSON).content(duplicateEmail))
                .andExpect(status().isConflict());

        String duplicatePhone = patientJson(
                "Synthetic Updated", "updated@example.test", "+10000000051",
                "FEMALE", "1990-01-02", "O_POSITIVE");
        mockMvc.perform(put("/api/v1/patients/{id}", first.id())
                        .contentType(APPLICATION_JSON).content(duplicatePhone))
                .andExpect(status().isConflict());
        mockMvc.perform(get("/api/v1/patients/{id}", second.id()))
                .andExpect(status().isOk());
    }

    @Test
    void updateAndStatusValidationReturnBadRequest() throws Exception {
        String missingName = VALID_PATIENT_JSON.replace(
                "  \"fullName\": \"Synthetic Patient\",\n", "");
        mockMvc.perform(put("/api/v1/patients/1")
                        .contentType(APPLICATION_JSON).content(missingName))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.fullName").exists());
        mockMvc.perform(patch("/api/v1/patients/1/status")
                        .contentType(APPLICATION_JSON).content("{\"status\":\"NOT_A_STATUS\"}"))
                .andExpect(status().isBadRequest());
    }
}
