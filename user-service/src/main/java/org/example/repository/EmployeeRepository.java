package org.example.repository;

import org.example.entity.Employee;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    @Override
    @EntityGraph(attributePaths = {"user", "department"})
    Optional<Employee> findById(Long id);

    @Override
    @EntityGraph(attributePaths = {"user", "department"})
    List<Employee> findAll();

    @EntityGraph(attributePaths = {"user", "department"})
    Optional<Employee> findByEmail(String email);

    @EntityGraph(attributePaths = {"user", "department"})
    Optional<Employee> findByUser_UserId(Long userId);

    boolean existsByEmail(String email);
}
