package org.example.patientservice;

import org.example.patientservice.dto.PatientResponse;
import org.example.patientservice.repository.PatientRepository;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.json.JsonMapper;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
abstract class PatientApiIntegrationSupport {
    protected static final String VALID_PATIENT_JSON = """
            {
              "fullName": "Synthetic Patient",
              "email": "synthetic.patient@example.test",
              "phoneNumber": "+10000000001",
              "gender": "FEMALE",
              "dateOfBirth": "1990-01-02",
              "address": "Synthetic test address",
              "bloodGroup": "O_POSITIVE",
              "allergies": "Synthetic test data",
              "medicalNotes": "Synthetic test data",
              "emergencyContactName": "Synthetic Contact",
              "emergencyContactPhone": "+10000000002",
              "insuranceProvider": "Synthetic Insurer",
              "insuranceNumber": "TEST-INS-001"
            }
            """;

    protected static final JsonMapper JSON_MAPPER = new JsonMapper();

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected PatientRepository patientRepository;

    @BeforeEach
    void clearIsolatedTestDatabase() {
        patientRepository.deleteAll();
    }

    protected PatientResponse createPatient(String json) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/patients")
                        .contentType(APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andReturn();
        return JSON_MAPPER.readValue(result.getResponse().getContentAsString(), PatientResponse.class);
    }

    protected String patientJson(String name, String email, String phone, String gender,
                                 String dateOfBirth, String bloodGroup) {
        return """
                {
                  "fullName": "%s",
                  "email": "%s",
                  "phoneNumber": "%s",
                  "gender": "%s",
                  "dateOfBirth": "%s",
                  "bloodGroup": "%s"
                }
                """.formatted(name, email, phone, gender, dateOfBirth, bloodGroup);
    }

    protected org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder jsonBody(
            org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request, String json) {
        return request.contentType(APPLICATION_JSON).content(json);
    }
}
