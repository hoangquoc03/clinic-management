package org.example.appointmentservice.integration.patient;

import org.example.appointmentservice.exception.ExternalServiceException;
import org.example.appointmentservice.exception.ExternalServiceTimeoutException;
import org.example.appointmentservice.exception.ResourceNotFoundException;
import org.example.appointmentservice.exception.ServiceUnavailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.util.concurrent.TimeoutException;

@Component
public class PatientServiceClient {
    private final RestClient restClient;

    public PatientServiceClient(RestClient.Builder builder,
                                @Value("${patient-service.base-url}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    public PatientResponse getPatient(Long patientId) {
        try {
            return restClient.get()
                    .uri("/api/v1/patients/internal/{id}/appointment", patientId)
                    .retrieve()
                    .onStatus(status -> status.value() == 400,
                            (request, response) -> { throw new ExternalServiceException(
                                    "Patient Service rejected the patient request"); })
                    .onStatus(status -> status.value() == 401 || status.value() == 403,
                            (request, response) -> { throw new ExternalServiceException(
                                    "Patient Service authorization failed"); })
                    .onStatus(status -> status.value() == 404,
                            (request, response) -> { throw new ResourceNotFoundException(
                                    "Patient not found"); })
                    .onStatus(status -> status.value() == 409 || status.value() == 422,
                            (request, response) -> { throw new ExternalServiceException(
                                    "Patient Service rejected the patient request"); })
                    .onStatus(status -> status.value() == 503,
                            (request, response) -> { throw new ServiceUnavailableException(
                                    "Patient Service is unavailable"); })
                    .onStatus(HttpStatusCode::is5xxServerError,
                            (request, response) -> { throw new ExternalServiceException(
                                    "Patient Service request failed"); })
                    .body(PatientResponse.class);
        } catch (ResourceNotFoundException | ExternalServiceException |
                 ServiceUnavailableException ex) {
            throw ex;
        } catch (RestClientResponseException ex) {
            throw new ExternalServiceException("Patient Service request failed");
        } catch (RestClientException ex) {
            Throwable cause = ex;
            while (cause != null) {
                if (cause instanceof TimeoutException || cause instanceof SocketTimeoutException) {
                    throw new ExternalServiceTimeoutException("Patient Service request timed out");
                }
                if (cause instanceof ConnectException) {
                    throw new ServiceUnavailableException("Patient Service is unavailable");
                }
                cause = cause.getCause();
            }
            throw new ExternalServiceException("Patient Service request failed");
        }
    }
}
