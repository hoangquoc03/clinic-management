package org.example.confirmationservice.exception;

public class ExternalServiceTimeoutException extends RuntimeException {
    public ExternalServiceTimeoutException(String message) {
        super(message);
    }

    public ExternalServiceTimeoutException(String message, Throwable cause) {
        super(message, cause);
    }
}
