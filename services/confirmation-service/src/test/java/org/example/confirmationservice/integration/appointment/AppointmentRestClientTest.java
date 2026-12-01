package org.example.confirmationservice.integration.appointment;

import com.sun.net.httpserver.HttpServer;
import org.example.confirmationservice.exception.ExternalServiceException;
import org.example.confirmationservice.exception.ExternalServiceTimeoutException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.HttpMessageConversionException;
import org.springframework.web.client.RestClientResponseException;

import java.io.IOException;
import java.net.ConnectException;
import java.net.InetSocketAddress;
import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeoutException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AppointmentRestClientTest {
    private HttpServer server;
    private String baseUrl;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void deserializesAppointmentDetails() {
        respond(200, "{\"id\":42,\"patientId\":7,\"status\":\"PENDING\",\"cancelled\":false}");

        AppointmentDetails details = client(3000, 5000).getAppointment(42L);

        assertEquals(42L, details.id());
        assertEquals(7L, details.patientId());
        assertEquals("PENDING", details.status());
        assertEquals(Boolean.FALSE, details.cancelled());
    }

    @Test
    void deserializesAppointmentDetailsWhenCancelledIsMissing() {
        respond(200, "{\"id\":42,\"patientId\":7,\"status\":\"PENDING\"}");

        AppointmentDetails details = client(3000, 5000).getAppointment(42L);

        assertEquals(42L, details.id());
        assertEquals(7L, details.patientId());
        assertEquals("PENDING", details.status());
        assertEquals(null, details.cancelled());
    }

    @Test
    void deserializesAppointmentDetailsWhenCancelledIsTrue() {
        respond(200, "{\"id\":42,\"patientId\":7,\"status\":\"PENDING\",\"cancelled\":true}");

        AppointmentDetails details = client(3000, 5000).getAppointment(42L);

        assertEquals(Boolean.TRUE, details.cancelled());
    }

    @Test
    void classifiesDownstream404AndRetainsExistingErrorContract() {
        respond(404, "{\"message\":\"not found\"}");

        ExternalServiceException exception = assertThrows(ExternalServiceException.class,
                () -> client(3000, 5000).getAppointment(42L));

        assertEquals("Appointment Service is unavailable or the appointment API is not available",
                exception.getMessage());
        assertInstanceOf(RestClientResponseException.class, exception.getCause());
        assertEquals(404, ((RestClientResponseException) exception.getCause())
                .getStatusCode().value());
    }

    @Test
    void mapsOther4xxToExternalServiceExceptionAndRetainsOriginalException() {
        respond(400, "{\"message\":\"invalid request\"}");

        ExternalServiceException exception = assertThrows(ExternalServiceException.class,
                () -> client(3000, 5000).getAppointment(42L));

        assertEquals("Appointment Service is unavailable or the appointment API is not available",
                exception.getMessage());
        assertInstanceOf(RestClientResponseException.class, exception.getCause());
        assertEquals(400, ((RestClientResponseException) exception.getCause())
                .getStatusCode().value());
    }

    @Test
    void maps5xxToExternalServiceExceptionAndRetainsOriginalException() {
        respond(503, "{\"message\":\"unavailable\"}");

        ExternalServiceException exception = assertThrows(ExternalServiceException.class,
                () -> client(3000, 5000).getAppointment(42L));

        assertEquals("Appointment Service is unavailable or the appointment API is not available",
                exception.getMessage());
        assertInstanceOf(RestClientResponseException.class, exception.getCause());
        assertEquals(503, ((RestClientResponseException) exception.getCause())
                .getStatusCode().value());
    }

    @Test
    void mapsConnectionRefusedAndRetainsOriginalException() throws IOException {
        int refusedPort = server.getAddress().getPort();
        server.stop(0);
        server = null;

        ExternalServiceException exception = assertThrows(ExternalServiceException.class,
                () -> new AppointmentRestClient("http://127.0.0.1:" + refusedPort, 300, 500)
                        .getAppointment(42L));

        assertEquals("Could not connect to Appointment Service", exception.getMessage());
        assertTrue(hasCause(exception.getCause(), ConnectException.class));
    }

    @Test
    void mapsReadTimeoutToTimeoutExceptionAndRetainsOriginalException() {
        server.createContext("/api/v1/appointments/42", exchange -> {
            try {
                Thread.sleep(500);
                byte[] body = "{\"id\":42,\"patientId\":7,\"status\":\"PENDING\"}"
                        .getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            } catch (IOException ignored) {
            } finally {
                exchange.close();
            }
        });

        ExternalServiceTimeoutException exception = assertThrows(
                ExternalServiceTimeoutException.class,
                () -> client(3000, 100).getAppointment(42L));

        assertTrue(hasCause(exception.getCause(), SocketTimeoutException.class)
                || hasCause(exception.getCause(), HttpTimeoutException.class)
                || hasCause(exception.getCause(), TimeoutException.class));
    }

    @Test
    void mapsMalformedJsonAndRetainsOriginalException() {
        respond(200, "{\"id\":\"not-a-number\",\"patientId\":7,\"status\":\"PENDING\"}");

        ExternalServiceException exception = assertThrows(ExternalServiceException.class,
                () -> client(3000, 5000).getAppointment(42L));

        assertEquals("Appointment Service returned an invalid response", exception.getMessage());
        assertTrue(hasCause(exception.getCause(), HttpMessageConversionException.class));
    }

    private AppointmentRestClient client(int connectTimeout, int readTimeout) {
        return new AppointmentRestClient(baseUrl, connectTimeout, readTimeout);
    }

    private void respond(int status, String body) {
        server.createContext("/api/v1/appointments/42", exchange -> {
            byte[] response = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, response.length);
            exchange.getResponseBody().write(response);
            exchange.close();
        });
    }

    private static boolean hasCause(Throwable exception, Class<? extends Throwable> type) {
        Throwable cause = exception;
        while (cause != null) {
            if (type.isInstance(cause)) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }
}
