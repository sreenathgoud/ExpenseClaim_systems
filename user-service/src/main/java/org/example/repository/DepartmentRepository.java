package org.example.repository;

import org.example.entity.Department;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DepartmentRepository extends JpaRepository<Department, Long> {

    @Override
    @EntityGraph(attributePaths = "manager")
    Optional<Department> findById(Long id);

    @Override
    @EntityGraph(attributePaths = "manager")
    List<Department> findAll();

    Optional<Department> findByDepartmentName(String departmentName);

    boolean existsByDepartmentName(String departmentName);

    boolean existsByManager_EmployeeId(Long employeeId);
}
