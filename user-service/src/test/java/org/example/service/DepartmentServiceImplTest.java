package org.example.service;

import org.example.entity.Department;
import org.example.entity.Employee;
import org.example.entity.User;
import org.example.exception.DepartmentNotFoundException;
import org.example.exception.EmployeeNotFoundException;
import org.example.mapper.DepartmentMapper;
import org.example.repository.DepartmentRepository;
import org.example.repository.EmployeeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DepartmentServiceImplTest {

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private DepartmentMapper departmentMapper;

    @InjectMocks
    private DepartmentServiceImpl departmentService;

    @Test
    void assignsActiveManagerFromSameDepartment() {
        Department department = department(3L);
        Employee manager = employee(14L, 3L, User.Role.MANAGER, true);
        when(departmentRepository.findById(3L)).thenReturn(Optional.of(department));
        when(employeeRepository.findById(14L)).thenReturn(Optional.of(manager));
        when(departmentRepository.save(department)).thenReturn(department);

        Department result = departmentService.assignManager(3L, 14L);

        assertSame(department, result);
        assertSame(manager, department.getManager());
        verify(departmentRepository).save(department);
    }

    @Test
    void rejectsManagerFromAnotherDepartment() {
        Department department = department(3L);
        Employee manager = employee(14L, 4L, User.Role.MANAGER, true);
        when(departmentRepository.findById(3L)).thenReturn(Optional.of(department));
        when(employeeRepository.findById(14L)).thenReturn(Optional.of(manager));

        assertThrows(ResponseStatusException.class,
                () -> departmentService.assignManager(3L, 14L));

        verify(departmentRepository, never()).save(any());
    }

    @Test
    void rejectsInactiveOrNonManagerAccounts() {
        Department department = department(3L);
        Employee employee = employee(14L, 3L, User.Role.EMPLOYEE, true);
        when(departmentRepository.findById(3L)).thenReturn(Optional.of(department));
        when(employeeRepository.findById(14L)).thenReturn(Optional.of(employee));

        assertThrows(ResponseStatusException.class,
                () -> departmentService.assignManager(3L, 14L));

        Employee inactiveManager = employee(14L, 3L, User.Role.MANAGER, false);
        when(employeeRepository.findById(14L)).thenReturn(Optional.of(inactiveManager));
        assertThrows(ResponseStatusException.class,
                () -> departmentService.assignManager(3L, 14L));

        verify(departmentRepository, never()).save(any());
    }

    @Test
    void unassignsManagerWhenNoEmployeeIdIsProvided() {
        Department department = department(3L);
        department.setManager(employee(14L, 3L, User.Role.MANAGER, true));
        when(departmentRepository.findById(3L)).thenReturn(Optional.of(department));
        when(departmentRepository.save(department)).thenReturn(department);

        Department result = departmentService.assignManager(3L, null);

        assertSame(department, result);
        assertNull(department.getManager());
        verifyNoInteractions(employeeRepository);
    }

    @Test
    void reportsMissingDepartmentOrManager() {
        when(departmentRepository.findById(3L)).thenReturn(Optional.empty());
        assertThrows(DepartmentNotFoundException.class,
                () -> departmentService.assignManager(3L, 14L));

        when(departmentRepository.findById(3L)).thenReturn(Optional.of(department(3L)));
        when(employeeRepository.findById(14L)).thenReturn(Optional.empty());
        assertThrows(EmployeeNotFoundException.class,
                () -> departmentService.assignManager(3L, 14L));
    }

    private Department department(Long id) {
        Department department = new Department();
        department.setDepartmentId(id);
        return department;
    }

    private Employee employee(Long id, Long departmentId, User.Role role, boolean active) {
        Department department = department(departmentId);
        User user = new User();
        user.setRole(role);
        user.setActive(active);
        Employee employee = new Employee();
        employee.setEmployeeId(id);
        employee.setDepartment(department);
        employee.setUser(user);
        return employee;
    }
}
