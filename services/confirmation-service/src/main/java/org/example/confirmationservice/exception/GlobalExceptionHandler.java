package org.example.confirmationservice.exception;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import org.example.confirmationservice.dto.response.ErrorResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;

@RestControllerAdvice
public class GlobalExceptionHandler {
        private static final Logger LOGGER = LoggerFactory.getLogger(GlobalExceptionHandler.class);

        @ExceptionHandler(ResourceNotFoundException.class)
        public ResponseEntity<ErrorResponse> notFound(ResourceNotFoundException exception,
                        HttpServletRequest request) {
                return response(HttpStatus.NOT_FOUND, exception.getMessage(), request, Map.of());
        }

        @ExceptionHandler({ DuplicateResourceException.class, InvalidConfirmationStateException.class,
                        BusinessException.class })
        public ResponseEntity<ErrorResponse> conflict(RuntimeException exception,
                        HttpServletRequest request) {
                return response(HttpStatus.CONFLICT, exception.getMessage(), request, Map.of());
        }

        @ExceptionHandler({ InvalidRequestException.class, InvalidConfirmationTokenException.class,
                        ConfirmationExpiredException.class })
        public ResponseEntity<ErrorResponse> badRequest(RuntimeException exception,
                        HttpServletRequest request) {
                HttpStatus status = exception instanceof InvalidConfirmationTokenException
                                ? HttpStatus.UNAUTHORIZED
                                : HttpStatus.BAD_REQUEST;
                return response(status, exception.getMessage(), request, Map.of());
        }

        @ExceptionHandler(ExternalServiceException.class)
        public ResponseEntity<ErrorResponse> unavailable(ExternalServiceException exception,
                        HttpServletRequest request) {
                return response(HttpStatus.SERVICE_UNAVAILABLE, exception.getMessage(), request, Map.of());
        }

        @ExceptionHandler(ExternalServiceTimeoutException.class)
        public ResponseEntity<ErrorResponse> timeout(
                        ExternalServiceTimeoutException exception, HttpServletRequest request) {
                return response(HttpStatus.GATEWAY_TIMEOUT, exception.getMessage(), request, Map.of());
        }

        @ExceptionHandler(MethodArgumentNotValidException.class)
        public ResponseEntity<ErrorResponse> validation(MethodArgumentNotValidException exception,
                        HttpServletRequest request) {
                Map<String, String> errors = new LinkedHashMap<>();
                for (FieldError fieldError : exception.getBindingResult().getFieldErrors()) {
                        errors.putIfAbsent(fieldError.getField(), fieldError.getDefaultMessage());
                }
                return response(HttpStatus.BAD_REQUEST, "Request validation failed", request, errors);
        }

        @ExceptionHandler({ ConstraintViolationException.class, MissingServletRequestParameterException.class,
                        MethodArgumentTypeMismatchException.class, HttpMessageNotReadableException.class,
                        HttpRequestMethodNotSupportedException.class, NoResourceFoundException.class })
        public ResponseEntity<ErrorResponse> invalidRequest(Exception exception,
                        HttpServletRequest request) {
                HttpStatus status = exception instanceof HttpRequestMethodNotSupportedException
                                ? HttpStatus.METHOD_NOT_ALLOWED
                                : HttpStatus.BAD_REQUEST;
                return response(status, "Request contains invalid or missing values", request, Map.of());
        }

        @ExceptionHandler({ DataIntegrityViolationException.class, OptimisticLockingFailureException.class })
        public ResponseEntity<ErrorResponse> conflictData(RuntimeException exception,
                        HttpServletRequest request) {
                return response(HttpStatus.CONFLICT,
                                "Request conflicts with existing data or concurrent state", request, Map.of());
        }

        @ExceptionHandler(Exception.class)
        public ResponseEntity<ErrorResponse> unexpected(Exception exception,
                        HttpServletRequest request) {
                LOGGER.error(
                                "Unexpected error while handling {} {}",
                                request.getMethod(),
                                request.getRequestURI(),
                                exception);
                return response(HttpStatus.INTERNAL_SERVER_ERROR,
                                "An unexpected system error occurred", request, Map.of());
        }

        private ResponseEntity<ErrorResponse> response(HttpStatus status, String message,
                        HttpServletRequest request,
                        Map<String, String> validationErrors) {
                ErrorResponse body = new ErrorResponse(Instant.now(), status.value(),
                                status.getReasonPhrase(), message, request.getRequestURI(), validationErrors);
                return ResponseEntity.status(status).body(body);
        }
}
