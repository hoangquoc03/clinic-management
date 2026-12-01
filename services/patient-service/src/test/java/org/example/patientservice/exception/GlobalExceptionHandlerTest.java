package org.example.patientservice.exception;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.example.patientservice.dto.ErrorResponse;
import org.example.patientservice.dto.PatientCreateRequest;
import org.example.patientservice.exception.BusinessException;
import org.example.patientservice.exception.ResourceNotFoundException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.http.ResponseEntity;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GlobalExceptionHandlerTest {
    private static final String EMAIL_MARKER = "private-marker@example.test";
    private static final String ALLERGIES_MARKER = "private-allergies-marker";
    private static final String NOTES_MARKER = "private-notes-marker";
    private static final String INVALID_ENUM_MARKER = "private-enum-marker";

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
    private final Logger logger = (Logger) LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private ListAppender<ILoggingEvent> logAppender;

    @BeforeEach
    void attachLogAppender() {
        logAppender = new ListAppender<>();
        logAppender.start();
        logger.addAppender(logAppender);
    }

    @AfterEach
    void detachLogAppender() {
        logger.detachAppender(logAppender);
        logAppender.stop();
    }

    @Test
    void invalidEnumIdentifiesFieldWithoutLoggingOrReturningSensitiveData() {
        HttpMessageNotReadableException exception = unreadableException("""
                {
                  "fullName": "Test Patient",
                  "email": "private-marker@example.test",
                  "phoneNumber": "+84901234567",
                  "gender": "MALE",
                  "dateOfBirth": "1995-05-20",
                  "bloodGroup": "private-enum-marker",
                  "allergies": "private-allergies-marker",
                  "medicalNotes": "private-notes-marker"
                }
                """);

        ResponseEntity<ErrorResponse> response = invokeHandler(exception);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Invalid value or format",
                response.getBody().validationErrors().get("bloodGroup"));
        assertEquals(1, logAppender.list.size());
        ILoggingEvent logEvent = logAppender.list.get(0);
        assertEquals(Level.WARN, logEvent.getLevel());
        assertTrue(logEvent.getFormattedMessage().contains("exception=HttpMessageNotReadableException"));
        assertTrue(logEvent.getFormattedMessage().contains("field=bloodGroup"));
        assertTrue(logEvent.getFormattedMessage().contains("expectedType=BloodGroup"));
        assertDoesNotContainSensitiveData(response.getBody().toString());
        assertDoesNotContainSensitiveData(logEvent.getFormattedMessage());
        assertNull(logEvent.getThrowableProxy());
    }

    @Test
    void invalidDateIdentifiesDateOfBirthField() {
        HttpMessageNotReadableException exception = unreadableException("""
                {
                  "fullName": "Test Patient",
                  "phoneNumber": "+84901234567",
                  "gender": "MALE",
                  "dateOfBirth": "not-a-date"
                }
                """);

        ResponseEntity<ErrorResponse> response = invokeHandler(exception);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Invalid value or format",
                response.getBody().validationErrors().get("dateOfBirth"));
        assertTrue(logAppender.list.get(0).getFormattedMessage().contains("field=dateOfBirth"));
        assertTrue(logAppender.list.get(0).getFormattedMessage().contains("expectedType=LocalDate"));
    }

    @Test
    void wrongJsonRootStructureReturnsNoFieldWhenJacksonCannotIdentifyOne() {
        HttpMessageNotReadableException exception = unreadableException("[]");

        ResponseEntity<ErrorResponse> response = invokeHandler(exception);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertTrue(response.getBody().validationErrors().isEmpty());
        assertTrue(logAppender.list.get(0).getFormattedMessage().contains("expectedType=PatientCreateRequest"));
    }

    @Test
    void malformedJsonReturnsSafeBadRequestWithoutField() {
        HttpMessageNotReadableException exception = unreadableException("{");

        ResponseEntity<ErrorResponse> response = invokeHandler(exception);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertTrue(response.getBody().validationErrors().isEmpty());
        assertEquals("Request contains invalid or missing values", response.getBody().message());
        assertDoesNotContainSensitiveData(response.getBody().toString());
    }

    @Test
    void dataIntegrityFailureReturnsGenericConflictWithoutDatabaseDetails() {
        var response = handler.handleDataConflict(
                new DataIntegrityViolationException("synthetic SQL and constraint details"),
                request());

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals("Request conflicts with existing data or violates a database constraint",
                response.getBody().message());
        assertFalse(response.getBody().toString().contains("synthetic SQL"));
    }

    @Test
    void notFoundAndBusinessErrorsKeepTheirConfiguredStatuses() {
        var notFound = handler.handleNotFound(
                new ResourceNotFoundException("Synthetic resource was not found"), request());
        var business = handler.handleBusiness(
                new BusinessException("Synthetic business conflict"), request());

        assertEquals(HttpStatus.NOT_FOUND, notFound.getStatusCode());
        assertEquals(HttpStatus.CONFLICT, business.getStatusCode());
    }

    @Test
    void unexpectedFailureReturnsGenericServerError() {
        var response = handler.handleUnexpected(
                new IllegalStateException("synthetic internal marker"), request());

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertEquals("An unexpected system error occurred", response.getBody().message());
        assertFalse(response.getBody().toString().contains("synthetic internal marker"));
    }

    private HttpMessageNotReadableException unreadableException(String json) {
        try {
            new JsonMapper().readValue(json, PatientCreateRequest.class);
        } catch (JacksonException exception) {
            return new HttpMessageNotReadableException("Request body could not be read", exception, null);
        }
        throw new AssertionError("Expected the JSON body to fail deserialization");
    }

    private ResponseEntity<ErrorResponse> invokeHandler(HttpMessageNotReadableException exception) {
        return handler.handleUnreadableMessage(exception, request());
    }

    private MockHttpServletRequest request() {
        return new MockHttpServletRequest("POST", "/api/v1/patients");
    }

    private void assertDoesNotContainSensitiveData(String output) {
        assertNotNull(output);
        assertFalse(output.contains(EMAIL_MARKER));
        assertFalse(output.contains(ALLERGIES_MARKER));
        assertFalse(output.contains(NOTES_MARKER));
        assertFalse(output.contains(INVALID_ENUM_MARKER));
    }
}
