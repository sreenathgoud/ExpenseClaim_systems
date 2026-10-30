package org.example.service;

import org.example.dto.EmployeeRequestDto;
import org.example.entity.Employee;
import org.example.exception.DepartmentNotFoundException;
import org.example.exception.DuplicateEmployeeEmailException;
import org.example.exception.EmployeeNotFoundException;
import org.example.exception.UserNotFoundException;
import org.example.repository.DepartmentRepository;
import org.example.repository.EmployeeRepository;
import org.example.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@Transactional
public class EmployeeServiceImpl implements EmployeeService {
    private final EmployeeRepository employees;
    private final UserRepository users;
    private final DepartmentRepository departments;

    public EmployeeServiceImpl(EmployeeRepository employees, UserRepository users, DepartmentRepository departments) {
        this.employees = employees;
        this.users = users;
        this.departments = departments;
    }

    private EmployeeNotFoundException notFound(Long id) { return new EmployeeNotFoundException("Employee not found: " + id); }

    @Override public Employee createEmployee(EmployeeRequestDto request) {
        if (employees.existsByEmail(request.email())) throw new DuplicateEmployeeEmailException(request.email());
        var user = users.findById(request.userId()).orElseThrow(() -> new UserNotFoundException("User not found: " + request.userId()));
        if (user.getEmployee() != null) throw new IllegalStateException("User already has an employee profile");
        var department = departments.findById(request.departmentId()).orElseThrow(() -> new DepartmentNotFoundException("Department not found: " + request.departmentId()));
        Employee employee = new Employee();
        employee.setUser(user);
        employee.setDepartment(department);
        employee.setFullName(request.fullName());
        employee.setEmail(request.email());
        return employees.save(employee);
    }

    @Override @Transactional(readOnly = true) public Employee getEmployeeById(Long id) { return employees.findById(id).orElseThrow(() -> notFound(id)); }
    @Override @Transactional(readOnly = true) public Employee getEmployeeByEmail(String email) { return employees.findByEmail(email).orElseThrow(() -> new EmployeeNotFoundException("Employee not found: " + email)); }
    @Override @Transactional(readOnly = true) public List<Employee> getAllEmployees() { return employees.findAll(); }

    @Override public Employee updateEmployee(Long id, EmployeeRequestDto request) {
        Employee employee = getEmployeeById(id);
        if (!employee.getEmail().equals(request.email()) && employees.existsByEmail(request.email())) throw new DuplicateEmployeeEmailException(request.email());
        var user = users.findById(request.userId()).orElseThrow(() -> new UserNotFoundException("User not found: " + request.userId()));
        if (user.getEmployee() != null && !user.getEmployee().getEmployeeId().equals(id)) throw new IllegalStateException("User already has an employee profile");
        var department = departments.findById(request.departmentId()).orElseThrow(() -> new DepartmentNotFoundException("Department not found: " + request.departmentId()));
        employee.setUser(user);
        employee.setDepartment(department);
        employee.setFullName(request.fullName());
        employee.setEmail(request.email());
        return employees.save(employee);
    }

    @Override public void deleteEmployee(Long id) { employees.delete(getEmployeeById(id)); }
}
