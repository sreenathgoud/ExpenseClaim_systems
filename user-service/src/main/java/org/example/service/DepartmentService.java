package org.example.service;

import org.example.dto.DepartmentRequestDto;
import org.example.entity.Department;

import java.util.List;

public interface DepartmentService {

    Department createDepartment(DepartmentRequestDto request);

    Department getDepartmentById(Long id);

    Department getDepartmentByName(String departmentName);

    List<Department> getAllDepartments();

    Department updateDepartment(Long id, DepartmentRequestDto request);

    Department assignManager(Long departmentId, Long managerEmployeeId);

    void deleteDepartment(Long id);
}
