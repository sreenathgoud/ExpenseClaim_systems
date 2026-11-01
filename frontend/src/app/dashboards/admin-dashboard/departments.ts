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
  managerId: number | null;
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
  departments: Department[] = [];
  employees: DepartmentEmployee[] = [];
  loadError = '';

  ngOnInit(): void {
    forkJoin({
      departments: this.employeeApi.getDepartments(),
      employees: this.employeeApi.refreshEmployees(),
    }).subscribe({
      next: ({ departments, employees }) => {
        this.departments = departments.map((department) => ({
          ...department,
          managerId:
            employees.find(
              (employee) =>
                employee.departmentId === department.departmentId &&
                employee.role === 'MANAGER',
            )?.employeeId ?? null,
        }));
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
      const hasManager = department.managerId !== null;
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
    return this.departments.filter((department) => department.managerId !== null).length;
  }

  employeesInDepartment(departmentId: number): DepartmentEmployee[] {
    return this.employees.filter((employee) => employee.departmentId === departmentId);
  }

  managerFor(department: Department): DepartmentEmployee | null {
    if (department.managerId === null) {
      return null;
    }

    return this.employees.find((employee) => employee.employeeId === department.managerId) ?? null;
  }

  viewDepartment(department: Department): void {
    this.selectedDepartment = department;
  }

  closeDetails(): void {
    this.selectedDepartment = null;
  }

  clearFilters(): void {
    this.searchText = '';
    this.managerFilter = '';
  }
}
