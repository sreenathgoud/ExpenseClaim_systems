package org.example.controller;

import jakarta.validation.Valid;
import org.example.dto.CreateEmployeeAccountRequestDto;
import org.example.dto.EmployeeRequestDto;
import org.example.dto.EmployeeResponseDto;
import org.example.mapper.EmployeeMapper;
import org.example.service.EmployeeService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/employees")
public class EmployeeController {

    private final EmployeeService employeeService;
    private final EmployeeMapper employeeMapper;

    public EmployeeController(EmployeeService employeeService, EmployeeMapper employeeMapper) {
        this.employeeService = employeeService;
        this.employeeMapper = employeeMapper;
    }

    @PostMapping
    public ResponseEntity<EmployeeResponseDto> createEmployeeAccount(
            @Valid @RequestBody CreateEmployeeAccountRequestDto request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(employeeMapper.toResponse(employeeService.createEmployeeAccount(request)));
    }

    @GetMapping("/me")
    public EmployeeResponseDto getCurrentEmployee(@AuthenticationPrincipal Jwt jwt) {
        return employeeMapper.toResponse(
                employeeService.getEmployeeByUserId(Long.valueOf(jwt.getSubject())));
    }

    @GetMapping
    public List<EmployeeResponseDto> getAllEmployees() {
        return employeeService.getAllEmployees().stream().map(employeeMapper::toResponse).toList();
    }

    @GetMapping("/{id}")
    public EmployeeResponseDto getEmployeeById(@PathVariable Long id) {
        return employeeMapper.toResponse(employeeService.getEmployeeById(id));
    }

    @GetMapping("/email/{email}")
    public EmployeeResponseDto getEmployeeByEmail(@PathVariable String email) {
        return employeeMapper.toResponse(employeeService.getEmployeeByEmail(email));
    }

    @PutMapping("/{id}")
    public EmployeeResponseDto updateEmployee(
            @PathVariable Long id,
            @Valid @RequestBody EmployeeRequestDto request
    ) {
        return employeeMapper.toResponse(employeeService.updateEmployee(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteEmployee(@PathVariable Long id) {
        employeeService.deleteEmployee(id);
        return ResponseEntity.noContent().build();
    }
}
