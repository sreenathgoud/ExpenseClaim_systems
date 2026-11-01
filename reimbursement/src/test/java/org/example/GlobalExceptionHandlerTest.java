package org.example;

import jakarta.servlet.http.HttpServletRequest;
import org.example.exception.ErrorResponse;
import org.example.exception.FinanceDecisionConflictException;
import org.example.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler exceptionHandler = new GlobalExceptionHandler();

    @Test
    void repeatedFinanceDecisionReturnsConflict() {
        HttpServletRequest request = new MockHttpServletRequest(
                "PUT", "/api/reimbursements/1/verify");

        ResponseEntity<ErrorResponse> response = exceptionHandler.handleFinanceDecisionConflict(
                new FinanceDecisionConflictException(
                        "Finance decision has already been made"),
                request);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
    }

    @Test
    void invalidRejectionReasonReturnsBadRequest() {
        HttpServletRequest request = new MockHttpServletRequest(
                "PUT", "/api/reimbursements/1/reject");

        ResponseEntity<ErrorResponse> response = exceptionHandler.handleBadRequest(
                new IllegalArgumentException("Rejection reason is required and must not be blank"),
                request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }
}
