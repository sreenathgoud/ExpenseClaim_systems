package org.example.dto;

import java.time.LocalDateTime;

public record EmployeeResponseDto(
        Long employeeId,
        Long userId,
        String username,
        String fullName,
        String email,
        Long departmentId,
        String departmentName,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}
