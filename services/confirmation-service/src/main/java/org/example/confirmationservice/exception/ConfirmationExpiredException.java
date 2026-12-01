package org.example.confirmationservice.exception;

public class ConfirmationExpiredException extends RuntimeException {
    public ConfirmationExpiredException(String message) { super(message); }
}
