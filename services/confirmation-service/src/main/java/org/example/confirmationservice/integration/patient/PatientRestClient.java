
package org.example.confirmationservice.integration.patient;

import org.example.confirmationservice.exception.ExternalServiceException;
import org.example.confirmationservice.exception.ExternalServiceTimeoutException;
import org.example.confirmationservice.exception.ResourceNotFoundException;
import org.slf4j.MDC;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.util.concurrent.TimeoutException;

@Component
public class PatientRestClient implements PatientClient {
    private final RestClient restClient;

    public PatientRestClient(
            @Value("${services.patient.base-url}") String baseUrl,
            @Value("${integration.http.connect-timeout-ms:3000}") int connectTimeout,
            @Value("${integration.http.read-timeout-ms:5000}") int readTimeout) {

        SimpleClientHttpRequestFactory requestFactory =
                new SimpleClientHttpRequestFactory();

        requestFactory.setConnectTimeout(connectTimeout);
        requestFactory.setReadTimeout(readTimeout);

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .requestInterceptor((request, body, execution) -> {
                    String traceId = MDC.get("trace.id");

                    if (traceId != null && !traceId.isBlank()) {
                        request.getHeaders().set("X-Trace-Id", traceId);
                    }

                    return execution.execute(request, body);
                })
                .build();
    }

    @Override
    public PatientDetails getPatient(Long patientId) {
        try {
            return restClient.get()
                    .uri("/api/v1/patients/internal/{id}/confirmation", patientId)
                    .retrieve()
                    .onStatus(status -> status.value() == 400,
                            (request, response) -> {
                                throw new ExternalServiceException(
                                        "Patient Service rejected the patient request");
                            })
                    .onStatus(status -> status.value() == 401 || status.value() == 403,
                            (request, response) -> {
                                throw new ExternalServiceException(
                                        "Patient Service authorization failed");
                            })
                    .onStatus(status -> status.value() == 404,
                            (request, response) -> {
                                throw new ResourceNotFoundException("Patient not found");
                            })
                    .onStatus(status -> status.value() == 409 || status.value() == 422,
                            (request, response) -> {
                                throw new ExternalServiceException(
                                        "Patient Service rejected the patient request");
                            })
                    .onStatus(status -> status.value() == 503,
                            (request, response) -> {
                                throw new ExternalServiceException(
                                        "Patient Service is unavailable");
                            })
                    .onStatus(HttpStatusCode::is5xxServerError,
                            (request, response) -> {
                                throw new ExternalServiceException(
                                        "Patient Service request failed");
                            })
                    .body(PatientDetails.class);

        } catch (ResourceNotFoundException exception) {
            throw exception;

        } catch (ExternalServiceException exception) {
            throw exception;

        } catch (RestClientException exception) {
            Throwable cause = exception;

            while (cause != null) {
                if (cause instanceof TimeoutException
                        || cause instanceof SocketTimeoutException) {
                    throw new ExternalServiceTimeoutException(
                            "Patient Service request timed out");
                }

                if (cause instanceof ConnectException) {
                    throw new ExternalServiceException(
                            "Patient Service is unavailable");
                }

                cause = cause.getCause();
            }

            throw new ExternalServiceException(
                    "Patient Service is unavailable or the patient API returned an invalid response");
        }
    }
}
