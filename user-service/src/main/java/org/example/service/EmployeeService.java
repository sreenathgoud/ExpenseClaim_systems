package org.example.service;

import org.example.dto.EmployeeRequestDto;
import org.example.entity.Employee;
import java.util.List;

public interface EmployeeService {
    Employee createEmployee(EmployeeRequestDto request);
    Employee getEmployeeById(Long id);
    Employee getEmployeeByEmail(String email);
    List<Employee> getAllEmployees();
    Employee updateEmployee(Long id, EmployeeRequestDto request);
    void deleteEmployee(Long id);
}
