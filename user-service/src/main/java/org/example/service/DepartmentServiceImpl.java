package org.example.service;

import org.example.dto.DepartmentRequestDto;
import org.example.entity.Department;
import org.example.entity.Employee;
import org.example.entity.User;
import org.example.exception.DepartmentNotFoundException;
import org.example.exception.DuplicateDepartmentNameException;
import org.example.exception.EmployeeNotFoundException;
import org.example.mapper.DepartmentMapper;
import org.example.repository.DepartmentRepository;
import org.example.repository.EmployeeRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional
public class DepartmentServiceImpl implements DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;
    private final DepartmentMapper departmentMapper;

    public DepartmentServiceImpl(
            DepartmentRepository departmentRepository,
            EmployeeRepository employeeRepository,
            DepartmentMapper departmentMapper
    ) {
        this.departmentRepository = departmentRepository;
        this.employeeRepository = employeeRepository;
        this.departmentMapper = departmentMapper;
    }

    @Override
    public Department createDepartment(DepartmentRequestDto request) {
        if (departmentRepository.existsByDepartmentName(request.departmentName())) {
            throw new DuplicateDepartmentNameException(request.departmentName());
        }
        return departmentRepository.save(departmentMapper.toEntity(request));
    }

    @Override
    @Transactional(readOnly = true)
    public Department getDepartmentById(Long id) {
        return departmentRepository.findById(id)
                .orElseThrow(() -> new DepartmentNotFoundException("Department not found: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public Department getDepartmentByName(String departmentName) {
        return departmentRepository.findByDepartmentName(departmentName)
                .orElseThrow(() -> new DepartmentNotFoundException(
                        "Department not found: " + departmentName
                ));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Department> getAllDepartments() {
        return departmentRepository.findAll();
    }

    @Override
    public Department updateDepartment(Long id, DepartmentRequestDto request) {
        Department existingDepartment = getDepartmentById(id);
        if (!existingDepartment.getDepartmentName().equals(request.departmentName())
                && departmentRepository.existsByDepartmentName(request.departmentName())) {
            throw new DuplicateDepartmentNameException(request.departmentName());
        }
        departmentMapper.updateEntity(request, existingDepartment);
        return departmentRepository.save(existingDepartment);
    }

    @Override
    public Department assignManager(Long departmentId, Long managerEmployeeId) {
        Department department = getDepartmentById(departmentId);
        if (managerEmployeeId == null) {
            department.setManager(null);
            return departmentRepository.save(department);
        }

        Employee manager = employeeRepository.findById(managerEmployeeId)
                .orElseThrow(() -> new EmployeeNotFoundException(
                        "Employee not found: " + managerEmployeeId));
        if (manager.getUser().getRole() != User.Role.MANAGER || !manager.getUser().isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The department manager must be an active account with the MANAGER role");
        }
        if (!departmentId.equals(manager.getDepartment().getDepartmentId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The department manager must belong to this department");
        }

        department.setManager(manager);
        return departmentRepository.save(department);
    }

    @Override
    public void deleteDepartment(Long id) {
        departmentRepository.delete(getDepartmentById(id));
    }
}
