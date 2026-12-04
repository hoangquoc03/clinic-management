
package org.example.confirmationservice.integration.appointment;

import org.example.confirmationservice.exception.ExternalServiceException;
import org.example.confirmationservice.exception.ExternalServiceTimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.converter.HttpMessageConversionException;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.util.concurrent.TimeoutException;

@Component
public class AppointmentRestClient implements AppointmentClient {
    private static final Logger LOGGER = LoggerFactory.getLogger(AppointmentRestClient.class);
    private static final String SERVICE_NAME = "Appointment Service";

    private final RestClient restClient;

    public AppointmentRestClient(
            @Value("${services.appointment.base-url}") String baseUrl,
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
    public AppointmentDetails getAppointment(Long appointmentId) {
        try {
            return restClient.get()
                    .uri("/api/v1/appointments/{id}", appointmentId)
                    .retrieve()
                    .body(AppointmentDetails.class);

        } catch (RestClientResponseException exception) {
            int status = exception.getStatusCode().value();
            logFailure(exception, status);

            if (status == 404) {
                throw new ExternalServiceException(
                        "Appointment Service is unavailable or the appointment API is not available",
                        exception);
            }

            if (exception.getStatusCode().is4xxClientError()) {
                throw new ExternalServiceException(
                        "Appointment Service is unavailable or the appointment API is not available",
                        exception);
            }

            if (exception.getStatusCode().is5xxServerError()) {
                throw new ExternalServiceException(
                        "Appointment Service is unavailable or the appointment API is not available",
                        exception);
            }

            throw new ExternalServiceException(
                    "Appointment Service returned an unexpected HTTP status",
                    exception);

        } catch (RestClientException exception) {
            Throwable rootCause = rootCause(exception);
            logFailure(exception, null);

            if (hasCause(exception, AppointmentRestClient::isTimeout)) {
                throw new ExternalServiceTimeoutException(
                        "Appointment Service request timed out",
                        exception);
            }

            if (hasCause(exception, ConnectException.class::isInstance)) {
                throw new ExternalServiceException(
                        "Could not connect to Appointment Service",
                        exception);
            }

            if (hasCause(exception, AppointmentRestClient::isDeserializationFailure)) {
                throw new ExternalServiceException(
                        "Appointment Service returned an invalid response",
                        exception);
            }

            throw new ExternalServiceException(
                    "Appointment Service request failed ("
                            + rootCause.getClass().getSimpleName() + ")",
                    exception);
        }
    }

    private static void logFailure(RestClientException exception, Integer status) {
        Throwable rootCause = rootCause(exception);
        String statusCategory = status == null ? "-" : statusCategory(status);

        LOGGER.warn(
                "Downstream request failed service={} exceptionType={} rootCauseType={} downstreamStatus={} statusCategory={}",
                SERVICE_NAME,
                exception.getClass().getName(),
                rootCause.getClass().getName(),
                status == null ? "-" : status,
                statusCategory);
    }

    private static String statusCategory(int status) {
        if (status == 404) {
            return "not_found";
        }
        if (status >= 400 && status < 500) {
            return "4xx";
        }
        if (status >= 500 && status < 600) {
            return "5xx";
        }
        return "other";
    }

    private static Throwable rootCause(Throwable exception) {
        Throwable cause = exception;

        while (cause.getCause() != null && cause.getCause() != cause) {
            cause = cause.getCause();
        }

        return cause;
    }

    private static boolean hasCause(
            Throwable exception,
            java.util.function.Predicate<Throwable> predicate) {

        Throwable cause = exception;

        while (cause != null) {
            if (predicate.test(cause)) {
                return true;
            }
            cause = cause.getCause();
        }

        return false;
    }

    private static boolean isTimeout(Throwable cause) {
        return cause instanceof TimeoutException
                || cause instanceof SocketTimeoutException
                || cause instanceof HttpTimeoutException;
    }

    private static boolean isDeserializationFailure(Throwable cause) {
        return cause instanceof HttpMessageConversionException;
    }
}
