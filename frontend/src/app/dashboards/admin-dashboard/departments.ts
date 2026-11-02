import { CommonModule } from '@angular/common';
import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import {
  Department,
  EmployeeAccount,
  EmployeeApiService,
} from '../../services/employee-api.service';

type DepartmentEmployee = EmployeeAccount;

@Component({
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  selector: 'app-departments',
  styleUrl: './departments.css',
  templateUrl: './departments.html',
})
export class Departments implements OnInit {
  private readonly employeeApi = inject(EmployeeApiService);
  private readonly changeDetector = inject(ChangeDetectorRef);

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
  newDepartmentName = '';
  departmentCreationMessage = '';
  departmentCreationError = '';
  isCreatingDepartment = false;

  ngOnInit(): void {
    forkJoin({
      departments: this.employeeApi.getDepartments(),
      employees: this.employeeApi.refreshEmployees(),
    }).subscribe({
      next: ({ departments, employees }) => {
        this.departments = departments;
        this.employees = employees;
        this.changeDetector.markForCheck();
      },
      error: (error: unknown) => {
        this.loadError = this.employeeApi.getErrorMessage(error);
        this.changeDetector.markForCheck();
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

  createDepartment(): void {
    const departmentName = this.newDepartmentName.trim();
    this.departmentCreationMessage = '';
    this.departmentCreationError = '';

    if (!departmentName) {
      this.departmentCreationError = 'Enter a department name.';
      return;
    }

    if (this.isCreatingDepartment) return;

    this.isCreatingDepartment = true;
    this.employeeApi.createDepartment({ departmentName }).subscribe({
      next: (department) => {
        this.departments = [...this.departments, department];
        this.newDepartmentName = '';
        this.clearFilters();
        this.departmentCreationMessage = `${department.departmentName} department created.`;
        this.isCreatingDepartment = false;
        this.changeDetector.markForCheck();
      },
      error: (error: unknown) => {
        this.departmentCreationError = this.employeeApi.getErrorMessage(error);
        this.isCreatingDepartment = false;
        this.changeDetector.markForCheck();
      },
    });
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
          this.changeDetector.markForCheck();
        },
        error: (error: unknown) => {
          this.managerAssignmentError = this.employeeApi.getErrorMessage(error);
          this.savingManagerDepartmentId = null;
          this.changeDetector.markForCheck();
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
