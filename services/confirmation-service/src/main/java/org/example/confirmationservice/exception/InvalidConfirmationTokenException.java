package org.example.confirmationservice.exception;

public class InvalidConfirmationTokenException extends RuntimeException {
    public InvalidConfirmationTokenException(String message) { super(message); }
}
