package org.example.appointmentservice.integration.doctor;

import org.example.appointmentservice.exception.BusinessException;
import org.example.appointmentservice.exception.ExternalServiceException;
import org.example.appointmentservice.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Component
public class DoctorServiceClient {
    private final RestClient restClient;

    public DoctorServiceClient(RestClient.Builder builder,
                               @Value("${doctor-service.base-url}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    public DoctorResponse getDoctor(Long doctorId) {
        try {
            return restClient.get()
                    .uri("/api/v1/doctors/{id}", doctorId)
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, (request, response) -> {
                        throw new ResourceNotFoundException("Doctor not found");
                    })
                    .onStatus(HttpStatusCode::is5xxServerError, (request, response) -> {
                        throw new ExternalServiceException("Doctor Service is unavailable");
                    })
                    .body(DoctorResponse.class);
        } catch (ResourceNotFoundException | ExternalServiceException ex) {
            throw ex;
        } catch (RestClientResponseException ex) {
            throw new ExternalServiceException("Doctor Service request failed");
        } catch (RestClientException ex) {
            throw new ExternalServiceException("Doctor Service is unavailable");
        }
    }

    public DoctorAvailabilityResponse getAvailability(Long doctorId,
                                                       LocalDateTime startDateTime,
                                                       LocalDateTime endDateTime) {
        try {
            return restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/api/v1/doctors/{doctorId}/availability")
                            .queryParam("startDateTime", startDateTime.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME))
                            .queryParam("endDateTime", endDateTime.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME))
                            .build(doctorId))
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, (request, response) -> {
                        throw new BusinessException("Doctor is not available for the requested time");
                    })
                    .onStatus(HttpStatusCode::is5xxServerError, (request, response) -> {
                        throw new ExternalServiceException("Doctor Service is unavailable");
                    })
                    .body(DoctorAvailabilityResponse.class);
        } catch (RestClientResponseException ex) {
            throw new ExternalServiceException("Doctor Service request failed");
        } catch (RestClientException ex) {
            throw new ExternalServiceException("Doctor Service is unavailable");
        }
    }

}
