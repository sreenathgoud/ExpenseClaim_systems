package org.example.mapper;

import org.example.dto.EmployeeResponseDto;
import org.example.entity.Employee;
import org.springframework.stereotype.Component;

@Component
public class EmployeeMapper {
    public EmployeeResponseDto toResponse(Employee employee) {
        return new EmployeeResponseDto(employee.getEmployeeId(), employee.getUser().getUserId(),
                employee.getUser().getUsername(), employee.getFullName(), employee.getEmail(),
                employee.getDepartment().getDepartmentId(), employee.getDepartment().getDepartmentName(),
                employee.getCreatedAt(), employee.getUpdatedAt());
    }
}
