import { CommonModule } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { EmployeeAccount, EmployeeApiService } from '../../services/employee-api.service';

type DepartmentEmployee = EmployeeAccount;

interface Department {
  departmentId: number;
  departmentName: string;
  managerEmployeeId: number | null;
}

@Component({
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  selector: 'app-departments',
  styleUrl: './departments.css',
  templateUrl: './departments.html',
})
export class Departments implements OnInit {
  private readonly employeeApi = inject(EmployeeApiService);

  searchText = '';
  managerFilter: 'assigned' | 'unassigned' | '' = '';
  selectedDepartment: Department | null = null;
  selectedManagerEmployeeId: number | null = null;
  departments: Department[] = [];
  employees: DepartmentEmployee[] = [];
  loadError = '';
  managerAssignmentMessage = '';
  managerAssignmentError = '';
  savingManagerDepartmentId: number | null = null;

  ngOnInit(): void {
    forkJoin({
      departments: this.employeeApi.getDepartments(),
      employees: this.employeeApi.refreshEmployees(),
    }).subscribe({
      next: ({ departments, employees }) => {
        this.departments = departments;
        this.employees = employees;
      },
      error: (error: unknown) => {
        this.loadError = this.employeeApi.getErrorMessage(error);
      },
    });
  }

  get filteredDepartments(): Department[] {
    const query = this.searchText.trim().toLowerCase();
    return this.departments.filter((department) => {
      const matchesSearch =
        !query ||
        String(department.departmentId).includes(query) ||
        department.departmentName.toLowerCase().includes(query);
      const hasManager = department.managerEmployeeId !== null;
      const matchesManager =
        !this.managerFilter ||
        (this.managerFilter === 'assigned' ? hasManager : !hasManager);
      return matchesSearch && matchesManager;
    });
  }

  get totalEmployees(): number {
    return this.employees.length;
  }

  get departmentsWithManagers(): number {
    return this.departments.filter((department) => department.managerEmployeeId !== null).length;
  }

  employeesInDepartment(departmentId: number): DepartmentEmployee[] {
    return this.employees.filter((employee) => employee.departmentId === departmentId);
  }

  managerFor(department: Department): DepartmentEmployee | null {
    if (department.managerEmployeeId === null) {
      return null;
    }

    return this.employees.find((employee) => employee.employeeId === department.managerEmployeeId) ?? null;
  }

  managersInDepartment(departmentId: number): DepartmentEmployee[] {
    return this.employees.filter(
      (employee) =>
        employee.departmentId === departmentId &&
        employee.role === 'MANAGER' &&
        employee.isActive,
    );
  }

  viewDepartment(department: Department): void {
    this.selectedDepartment = department;
    this.selectedManagerEmployeeId = department.managerEmployeeId;
    this.managerAssignmentMessage = '';
    this.managerAssignmentError = '';
  }

  assignManager(department: Department): void {
    if (this.savingManagerDepartmentId !== null) return;

    this.savingManagerDepartmentId = department.departmentId;
    this.managerAssignmentMessage = '';
    this.managerAssignmentError = '';
    this.employeeApi
      .assignDepartmentManager(department.departmentId, this.selectedManagerEmployeeId)
      .subscribe({
        next: (updatedDepartment) => {
          department.managerEmployeeId = updatedDepartment.managerEmployeeId;
          this.selectedManagerEmployeeId = updatedDepartment.managerEmployeeId;
          this.managerAssignmentMessage = 'Department manager assignment was saved.';
          this.savingManagerDepartmentId = null;
        },
        error: (error: unknown) => {
          this.managerAssignmentError = this.employeeApi.getErrorMessage(error);
          this.savingManagerDepartmentId = null;
        },
      });
  }

  closeDetails(): void {
    this.selectedDepartment = null;
    this.managerAssignmentMessage = '';
    this.managerAssignmentError = '';
  }

  clearFilters(): void {
    this.searchText = '';
    this.managerFilter = '';
  }
}
