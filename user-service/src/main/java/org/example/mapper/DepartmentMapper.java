package org.example.mapper;

import org.example.dto.DepartmentRequestDto;
import org.example.dto.DepartmentResponseDto;
import org.example.entity.Department;
import org.springframework.stereotype.Component;

@Component
public class DepartmentMapper {

    public Department toEntity(DepartmentRequestDto request) {
        Department department = new Department();
        department.setDepartmentName(request.departmentName());
        return department;
    }

    public void updateEntity(DepartmentRequestDto request, Department department) {
        department.setDepartmentName(request.departmentName());
    }

    public DepartmentResponseDto toResponse(Department department) {
        return new DepartmentResponseDto(
                department.getDepartmentId(),
                department.getDepartmentName(),
                department.getManager() == null ? null : department.getManager().getEmployeeId()
        );
    }
}
