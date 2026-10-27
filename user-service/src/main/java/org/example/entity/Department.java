package org.example.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.EqualsAndHashCode;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "departments")
@Data
@NoArgsConstructor
public class Department {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "department_id")
    private Long departmentId;

    @NotBlank
    @Size(max = 100)
    @Column(
            name = "department_name",
            nullable = false,
            unique = true,
            length = 100
    )
    private String departmentName;

    // Manager of this department
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "manager_id", unique = true)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Employee manager;

    // One department can have many employees
    @OneToMany(
            mappedBy = "department",
            fetch = FetchType.LAZY
    )
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<Employee> employees = new ArrayList<>();

    // Maintain both sides of the relationship
    public void addEmployee(Employee employee) {
        if (employee == null) {
            throw new IllegalArgumentException(
                    "Employee cannot be null"
            );
        }

        if (!employees.contains(employee)) {
            employees.add(employee);
        }

        if (employee.getDepartment() != this) {
            employee.setDepartment(this);
        }
    }
}