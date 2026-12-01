package org.example.appointmentservice.integration.confirmation;

import org.example.appointmentservice.exception.ExternalServiceException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class ConfirmationServiceClient {
    private final RestClient restClient;

    public ConfirmationServiceClient(RestClient.Builder builder,
                                     @Value("${confirmation-service.base-url}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    public ConfirmationResponse createConfirmation(ConfirmationRequest request,
                                                   String idempotencyKey) {
        try {
            return restClient.post()
                    .uri("/api/v1/confirmations")
                    .header("Idempotency-Key", idempotencyKey)
                    .body(request)
                    .retrieve()
                    .onStatus(status -> status.is4xxClientError() || status.is5xxServerError(),
                            (httpRequest, httpResponse) -> {
                                throw new ExternalServiceException("Confirmation Service request failed");
                            })
                    .body(ConfirmationResponse.class);
        } catch (ExternalServiceException ex) {
            throw ex;
        } catch (RestClientException ex) {
            throw new ExternalServiceException("Confirmation Service is unavailable");
        }
    }
}
