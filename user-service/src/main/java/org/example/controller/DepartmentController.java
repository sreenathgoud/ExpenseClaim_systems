package org.example.controller;

import jakarta.validation.Valid;
import org.example.dto.DepartmentManagerRequestDto;
import org.example.dto.DepartmentRequestDto;
import org.example.dto.DepartmentResponseDto;
import org.example.mapper.DepartmentMapper;
import org.example.service.DepartmentService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/departments")
public class DepartmentController {

    private final DepartmentService departmentService;
    private final DepartmentMapper departmentMapper;

    public DepartmentController(DepartmentService departmentService, DepartmentMapper departmentMapper) {
        this.departmentService = departmentService;
        this.departmentMapper = departmentMapper;
    }

    @PostMapping
    public ResponseEntity<DepartmentResponseDto> createDepartment(
            @Valid @RequestBody DepartmentRequestDto request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(departmentMapper.toResponse(departmentService.createDepartment(request)));
    }

    @GetMapping
    public ResponseEntity<List<DepartmentResponseDto>> getAllDepartments() {
        return ResponseEntity.ok(departmentService.getAllDepartments().stream()
                .map(departmentMapper::toResponse).toList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<DepartmentResponseDto> getDepartmentById(@PathVariable Long id) {
        return ResponseEntity.ok(departmentMapper.toResponse(departmentService.getDepartmentById(id)));
    }

    @GetMapping("/name/{departmentName}")
    public ResponseEntity<DepartmentResponseDto> getDepartmentByName(@PathVariable String departmentName) {
        return ResponseEntity.ok(departmentMapper.toResponse(departmentService.getDepartmentByName(departmentName)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<DepartmentResponseDto> updateDepartment(
            @PathVariable Long id, @Valid @RequestBody DepartmentRequestDto request) {
        return ResponseEntity.ok(departmentMapper.toResponse(departmentService.updateDepartment(id, request)));
    }

    @PutMapping("/{id}/manager")
    public ResponseEntity<DepartmentResponseDto> assignManager(
            @PathVariable Long id,
            @RequestBody DepartmentManagerRequestDto request) {
        return ResponseEntity.ok(departmentMapper.toResponse(
                departmentService.assignManager(id, request.managerEmployeeId())));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDepartment(@PathVariable Long id) {
        departmentService.deleteDepartment(id);
        return ResponseEntity.noContent().build();
    }
}
