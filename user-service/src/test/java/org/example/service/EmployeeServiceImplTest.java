package org.example.service;

import org.example.dto.CreateEmployeeAccountRequestDto;
import org.example.entity.Department;
import org.example.entity.Employee;
import org.example.entity.User;
import org.example.repository.DepartmentRepository;
import org.example.repository.EmployeeRepository;
import org.example.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceImplTest {

    @Mock
    private EmployeeRepository employees;

    @Mock
    private UserRepository users;

    @Mock
    private DepartmentRepository departments;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private EmployeeServiceImpl employeeService;

    @Test
    void createsEmployeeAccountWithSelectedManagerRole() {
        Department department = new Department();
        department.setDepartmentId(3L);
        when(users.existsByUsername("manager")).thenReturn(false);
        when(employees.existsByEmail("manager@example.com")).thenReturn(false);
        when(departments.findById(3L)).thenReturn(Optional.of(department));
        when(passwordEncoder.encode("secure-password")).thenReturn("password-hash");
        when(users.saveAndFlush(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(employees.saveAndFlush(any(Employee.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CreateEmployeeAccountRequestDto request = new CreateEmployeeAccountRequestDto(
                "manager",
                "secure-password",
                "Test Manager",
                "manager@example.com",
                3L,
                User.Role.MANAGER);

        Employee created = employeeService.createEmployeeAccount(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(users).saveAndFlush(userCaptor.capture());
        assertEquals(User.Role.MANAGER, userCaptor.getValue().getRole());
        assertEquals("password-hash", userCaptor.getValue().getPasswordHash());
        assertSame(department, created.getDepartment());
    }

    @Test
    void createsEmployeeAccountWithSelectedFinanceRole() {
        Department department = new Department();
        department.setDepartmentId(3L);
        when(users.existsByUsername("finance")).thenReturn(false);
        when(employees.existsByEmail("finance@example.com")).thenReturn(false);
        when(departments.findById(3L)).thenReturn(Optional.of(department));
        when(passwordEncoder.encode("secure-password")).thenReturn("password-hash");
        when(users.saveAndFlush(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(employees.saveAndFlush(any(Employee.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CreateEmployeeAccountRequestDto request = new CreateEmployeeAccountRequestDto(
                "finance",
                "secure-password",
                "Finance Executive",
                "finance@example.com",
                3L,
                User.Role.FINANCE_EXECUTIVE);

        employeeService.createEmployeeAccount(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(users).saveAndFlush(userCaptor.capture());
        assertEquals(User.Role.FINANCE_EXECUTIVE, userCaptor.getValue().getRole());
    }

    @Test
    void doesNotAllowCreatingAnAdministratorThroughEmployeeEndpoint() {
        when(users.existsByUsername("admin")).thenReturn(false);
        when(employees.existsByEmail("admin@example.com")).thenReturn(false);

        CreateEmployeeAccountRequestDto request = new CreateEmployeeAccountRequestDto(
                "admin",
                "secure-password",
                "Not an Admin",
                "admin@example.com",
                3L,
                User.Role.ADMIN);

        assertThrows(ResponseStatusException.class,
                () -> employeeService.createEmployeeAccount(request));

        verifyNoInteractions(departments, passwordEncoder);
        verify(users, never()).saveAndFlush(any());
        verify(employees, never()).saveAndFlush(any());
    }
}
