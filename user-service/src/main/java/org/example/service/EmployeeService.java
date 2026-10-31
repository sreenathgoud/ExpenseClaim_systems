package org.example.service;

import org.example.dto.EmployeeRequestDto;
import org.example.dto.CreateEmployeeAccountRequestDto;
import org.example.entity.Employee;
import java.util.List;

public interface EmployeeService {
    Employee createEmployeeAccount(CreateEmployeeAccountRequestDto request);
    Employee getEmployeeById(Long id);
    Employee getEmployeeByUserId(Long userId);
    Employee getEmployeeByEmail(String email);
    List<Employee> getAllEmployees();
    Employee updateEmployee(Long id, EmployeeRequestDto request);
    void deleteEmployee(Long id);
}
