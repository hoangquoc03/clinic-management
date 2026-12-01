package org.example.confirmationservice.exception;

public class InvalidConfirmationStateException extends RuntimeException {
    public InvalidConfirmationStateException(String message) { super(message); }
}
