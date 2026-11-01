package org.example.expenseservice.Exception;

public class BusinessConflictException extends IllegalArgumentException {
    public BusinessConflictException(String message) {
        super(message);
    }
}
