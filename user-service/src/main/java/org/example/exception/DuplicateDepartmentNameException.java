package org.example.exception;

public class DuplicateDepartmentNameException extends RuntimeException {
    public DuplicateDepartmentNameException(String departmentName) {
        super("Department name already exists: " + departmentName);
    }
}
