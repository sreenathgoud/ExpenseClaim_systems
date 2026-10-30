package org.example.controller;

import jakarta.validation.Valid;
import org.example.dto.EmployeeRequestDto;
import org.example.dto.EmployeeResponseDto;
import org.example.mapper.EmployeeMapper;
import org.example.service.EmployeeService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/employees")
public class EmployeeController {
    private final EmployeeService service;
    private final EmployeeMapper mapper;
    public EmployeeController(EmployeeService service, EmployeeMapper mapper) { this.service = service; this.mapper = mapper; }

    @PostMapping public ResponseEntity<EmployeeResponseDto> create(@Valid @RequestBody EmployeeRequestDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toResponse(service.createEmployee(request)));
    }
    @GetMapping public List<EmployeeResponseDto> list() { return service.getAllEmployees().stream().map(mapper::toResponse).toList(); }
    @GetMapping("/{id}") public EmployeeResponseDto get(@PathVariable Long id) { return mapper.toResponse(service.getEmployeeById(id)); }
    @GetMapping("/email/{email}") public EmployeeResponseDto byEmail(@PathVariable String email) { return mapper.toResponse(service.getEmployeeByEmail(email)); }
    @PutMapping("/{id}") public EmployeeResponseDto update(@PathVariable Long id, @Valid @RequestBody EmployeeRequestDto request) { return mapper.toResponse(service.updateEmployee(id, request)); }
    @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable Long id) { service.deleteEmployee(id); return ResponseEntity.noContent().build(); }
}
