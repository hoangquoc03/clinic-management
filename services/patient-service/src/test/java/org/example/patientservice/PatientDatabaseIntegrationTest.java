package org.example.patientservice;

import org.example.patientservice.entity.Patient;
import org.example.patientservice.enums.BloodGroup;
import org.example.patientservice.enums.Gender;
import org.example.patientservice.enums.PatientStatus;
import jakarta.persistence.Column;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDate;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PatientDatabaseIntegrationTest extends PatientApiIntegrationSupport {
    @ParameterizedTest
    @EnumSource(BloodGroup.class)
    void persistsEveryBloodGroupEnumValue(BloodGroup bloodGroup) throws Exception {
        String request = patientJson(
                "Synthetic Blood Group", "blood-" + bloodGroup.name().toLowerCase() + "@example.test",
                "+10000000091", "OTHER", "1980-01-01", bloodGroup.name());

        var result = mockMvc.perform(post("/api/v1/patients")
                        .contentType(APPLICATION_JSON).content(request))
                .andExpect(status().isCreated())
                .andReturn();
        var response = JSON_MAPPER.readValue(
                result.getResponse().getContentAsString(), org.example.patientservice.dto.PatientResponse.class);
        assertEquals(bloodGroup,
                patientRepository.findById(response.id()).orElseThrow().getBloodGroup());
    }

    @ParameterizedTest
    @EnumSource(Gender.class)
    void persistsEveryGenderEnumValue(Gender gender) throws Exception {
        String request = patientJson(
                "Synthetic Gender", "gender-" + gender.name().toLowerCase() + "@example.test",
                "+10000000092", gender.name(), "1980-01-01", "O_POSITIVE");

        var response = createPatient(request);
        assertEquals(gender, patientRepository.findById(response.id()).orElseThrow().getGender());
    }

    @Test
    void bloodGroupMappingLengthAccommodatesEveryEnumValue() throws NoSuchFieldException {
        int columnLength = Patient.class.getDeclaredField("bloodGroup")
                .getAnnotation(Column.class)
                .length();
        int longestEnumValue = Arrays.stream(BloodGroup.values())
                .mapToInt(value -> value.name().length())
                .max()
                .orElseThrow();

        assertTrue(columnLength >= longestEnumValue,
                "blood_group length " + columnLength + " is shorter than enum value length " + longestEnumValue);
    }

    @ParameterizedTest
    @EnumSource(UniqueField.class)
    void databaseEnforcesUniquePatientCodeEmailAndPhone(UniqueField uniqueField) throws Exception {
        var existing = createPatient(VALID_PATIENT_JSON);
        Patient duplicate = patientForConstraintTest(uniqueField);
        if (uniqueField == UniqueField.PATIENT_CODE) {
            duplicate.setPatientCode(existing.patientCode());
        } else if (uniqueField == UniqueField.EMAIL) {
            duplicate.setEmail("synthetic.patient@example.test");
        } else {
            duplicate.setPhoneNumber("+10000000001");
        }

        assertThrows(DataIntegrityViolationException.class,
                () -> patientRepository.saveAndFlush(duplicate));
    }

    private Patient patientForConstraintTest(UniqueField uniqueField) {
        Patient patient = new Patient();
        patient.setPatientCode("PAT-DB-UNIQUE-TEST");
        patient.setFullName("Synthetic Constraint");
        patient.setEmail("constraint-" + uniqueField.name().toLowerCase() + "@example.test");
        patient.setPhoneNumber("+10000000093");
        patient.setGender(Gender.OTHER);
        patient.setDateOfBirth(LocalDate.of(1980, 1, 1));
        patient.setStatus(PatientStatus.ACTIVE);
        return patient;
    }

    private enum UniqueField {
        PATIENT_CODE,
        EMAIL,
        PHONE
    }
}
