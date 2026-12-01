package org.example.appointmentservice.exception;

public class ExternalServiceTimeoutException extends RuntimeException {
    public ExternalServiceTimeoutException(String message) {
        super(message);
    }
}
