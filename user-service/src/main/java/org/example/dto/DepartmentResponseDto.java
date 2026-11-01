package org.example.dto;

public record DepartmentResponseDto(
        Long departmentId,
        String departmentName,
        Long managerEmployeeId
) {
}
