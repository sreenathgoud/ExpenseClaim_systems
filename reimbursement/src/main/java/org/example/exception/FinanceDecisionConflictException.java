package org.example.exception;

public class FinanceDecisionConflictException extends IllegalStateException {

    public FinanceDecisionConflictException(String message) {
        super(message);
    }
}
