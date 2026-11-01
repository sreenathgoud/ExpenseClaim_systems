package org.example.exceptions;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.server.ResponseStatusException;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
    private final MockHttpServletRequest request = request("/api/claims/7/approval");

    @Test
    void responseStatusNotFoundProducesUsefulProblemDetailWithoutCauseLeakage() {
        assertStatusResponse(HttpStatus.NOT_FOUND, "Approval was not found",
                new SQLException("select * from approvals; password=secret"));
    }

    @Test
    void responseStatusConflictProducesUsefulProblemDetailWithoutCauseLeakage() {
        assertStatusResponse(HttpStatus.CONFLICT, "A decision already exists",
                new IllegalStateException("internal.database.DuplicateKeyFailure"));
    }

    @Test
    void responseStatusBadRequestProducesUsefulProblemDetail() {
        assertStatusResponse(HttpStatus.BAD_REQUEST, "The request is invalid",
                new IllegalArgumentException("internal validation implementation detail"));
    }

    @Test
    void validationFailureIdentifiesInvalidFieldWithoutExposingInternalDetails() throws Exception {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "request");
        bindingResult.addError(new FieldError("request", "decision", null, false,
                null, null, "Decision is required"));
        MethodArgumentNotValidException exception = new MethodArgumentNotValidException(
                new org.springframework.core.MethodParameter(
                        GlobalExceptionHandlerTest.class.getDeclaredMethod("requestParameter", Object.class), 0),
                bindingResult);

        ResponseEntity<ProblemDetail> response = handler.handleValidation(exception, request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(400, response.getBody().getStatus());
        assertEquals("Bad Request", response.getBody().getTitle());
        assertTrue(response.getBody().getDetail().contains("decision"));
        assertTrue(response.getBody().getDetail().contains("Decision is required"));
        assertEquals("/api/claims/7/approval", response.getBody().getInstance().toString());
        assertTrue(response.getBody().getProperties().containsKey("errors"));
        assertNoInternalDetails(response.getBody());
    }

    @Test
    void malformedRequestBodyReturnsSafeBadRequestProblemDetail() {
        HttpMessageNotReadableException exception = new HttpMessageNotReadableException(
                "parser details", new IllegalArgumentException("internal.parser.JsonDecodeException"), null);

        ResponseEntity<ProblemDetail> response = handler.handleUnreadableBody(exception, request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Bad Request", response.getBody().getTitle());
        assertEquals("Request body is invalid or malformed.", response.getBody().getDetail());
        assertEquals("/api/claims/7/approval", response.getBody().getInstance().toString());
        assertNoInternalDetails(response.getBody());
    }

    @Test
    void unexpectedExceptionReturnsGenericSafeInternalServerError() {
        Exception exception = new IllegalStateException(
                "SQL select * from approvals; password=secret; internal.DatabaseFailure");

        ResponseEntity<ProblemDetail> response = handler.handleUnexpected(exception, request);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertEquals(500, response.getBody().getStatus());
        assertEquals("Internal Server Error", response.getBody().getTitle());
        assertEquals("An unexpected error occurred.", response.getBody().getDetail());
        assertEquals("/api/claims/7/approval", response.getBody().getInstance().toString());
        assertNoInternalDetails(response.getBody());
    }

    private static MockHttpServletRequest request(String path) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI(path);
        return request;
    }

    private void assertStatusResponse(HttpStatus status, String reason, Throwable cause) {
        ResponseStatusException exception = new ResponseStatusException(status, reason, cause);

        ResponseEntity<ProblemDetail> response = handler.handleStatus(exception, request);

        assertEquals(status, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(status.value(), response.getBody().getStatus());
        assertEquals(status.getReasonPhrase(), response.getBody().getTitle());
        assertEquals(reason, response.getBody().getDetail());
        assertEquals("/api/claims/7/approval", response.getBody().getInstance().toString());
        assertNoInternalDetails(response.getBody());
    }

    private void assertNoInternalDetails(ProblemDetail body) {
        String responseContent = body.getStatus() + " " + body.getTitle() + " " + body.getDetail()
                + " " + body.getProperties();
        assertFalse(responseContent.contains("SQLException"));
        assertFalse(responseContent.contains("password=secret"));
        assertFalse(responseContent.contains("select * from approvals"));
        assertFalse(responseContent.contains("SQL"));
        assertFalse(responseContent.contains("DuplicateKeyFailure"));
        assertFalse(responseContent.contains("IllegalStateException"));
        assertFalse(responseContent.contains("JsonDecodeException"));
        assertFalse(responseContent.contains("DatabaseFailure"));
        assertFalse(responseContent.contains("at org."));
        assertFalse(responseContent.contains("stackTrace"));
    }

    @SuppressWarnings("unused")
    private void requestParameter(Object request) { }
}
