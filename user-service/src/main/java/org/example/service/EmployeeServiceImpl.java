package org.example.service;

import org.example.dto.EmployeeRequestDto;
import org.example.dto.CreateEmployeeAccountRequestDto;
import org.example.entity.Employee;
import org.example.entity.User;
import org.example.exception.DepartmentNotFoundException;
import org.example.exception.DuplicateEmployeeEmailException;
import org.example.exception.DuplicateUsernameException;
import org.example.exception.EmployeeNotFoundException;
import org.example.repository.DepartmentRepository;
import org.example.repository.EmployeeRepository;
import org.example.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
@Transactional
public class EmployeeServiceImpl implements EmployeeService {
    private final EmployeeRepository employees;
    private final UserRepository users;
    private final DepartmentRepository departments;
    private final PasswordEncoder passwordEncoder;

    public EmployeeServiceImpl(
            EmployeeRepository employees,
            UserRepository users,
            DepartmentRepository departments,
            PasswordEncoder passwordEncoder
    ) {
        this.employees = employees;
        this.users = users;
        this.departments = departments;
        this.passwordEncoder = passwordEncoder;
    }

    private EmployeeNotFoundException notFound(Long id) {
        return new EmployeeNotFoundException("Employee not found: " + id);
    }

    @Override
    public Employee createEmployeeAccount(CreateEmployeeAccountRequestDto request) {
        if (users.existsByUsername(request.username())) {
            throw new DuplicateUsernameException(request.username());
        }
        if (employees.existsByEmail(request.email())) {
            throw new DuplicateEmployeeEmailException(request.email());
        }
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password cannot exceed 72 UTF-8 bytes");
        }
        if (request.role() == User.Role.ADMIN) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Employee accounts cannot be created with the ADMIN role");
        }
        var department = departments.findById(request.departmentId())
                .orElseThrow(() -> new DepartmentNotFoundException(
                        "Department not found: " + request.departmentId()));

        User user = new User();
        user.setUsername(request.username());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(request.role());
        user.setActive(true);
        users.saveAndFlush(user);

        Employee employee = new Employee();
        employee.setUser(user);
        employee.setDepartment(department);
        employee.setFullName(request.fullName());
        employee.setEmail(request.email());
        return employees.saveAndFlush(employee);
    }

    @Override
    @Transactional(readOnly = true)
    public Employee getEmployeeById(Long id) {
        return employees.findById(id).orElseThrow(() -> notFound(id));
    }

    @Override
    @Transactional(readOnly = true)
    public Employee getEmployeeByUserId(Long userId) {
        return employees.findByUser_UserId(userId)
                .orElseThrow(() -> new EmployeeNotFoundException(
                        "Employee profile not found for user: " + userId));
    }

    @Override
    @Transactional(readOnly = true)
    public Employee getEmployeeByEmail(String email) {
        return employees.findByEmail(email)
                .orElseThrow(() -> new EmployeeNotFoundException("Employee not found: " + email));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Employee> getAllEmployees() {
        return employees.findAll();
    }

    @Override
    public Employee updateEmployee(Long id, EmployeeRequestDto request) {
        Employee employee = getEmployeeById(id);
        if (!employee.getEmail().equals(request.email()) && employees.existsByEmail(request.email())) {
            throw new DuplicateEmployeeEmailException(request.email());
        }
        var department = departments.findById(request.departmentId())
                .orElseThrow(() -> new DepartmentNotFoundException(
                        "Department not found: " + request.departmentId()));
        if (!employee.getDepartment().getDepartmentId().equals(department.getDepartmentId())
                && departments.existsByManager_EmployeeId(employee.getEmployeeId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unassign this employee as the department manager before moving them");
        }
        employee.setDepartment(department);
        employee.setFullName(request.fullName());
        employee.setEmail(request.email());
        return employees.save(employee);
    }

    @Override
    public void deleteEmployee(Long id) {
        Employee employee = getEmployeeById(id);
        if (departments.existsByManager_EmployeeId(id)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unassign this employee as the department manager before deleting them");
        }
        employees.delete(employee);
    }
}
