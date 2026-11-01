import { CommonModule } from '@angular/common';
import { Component } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';

interface DepartmentEmployee {
  employeeId: number;
  fullName: string;
  username: string;
  email: string;
  departmentId: number;
  role: 'ADMIN' | 'EMPLOYEE' | 'MANAGER' | 'FINANCE_EXECUTIVE';
  isActive: boolean;
}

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
export class Departments {
  readonly sampleData = true;
  searchText = '';
  managerFilter: 'assigned' | 'unassigned' | '' = '';
  selectedDepartment: Department | null = null;

  readonly departments: Department[] = [
    { departmentId: 1, departmentName: 'Engineering', managerId: 1003 },
    { departmentId: 2, departmentName: 'Finance', managerId: 1006 },
    { departmentId: 3, departmentName: 'Operations', managerId: null },
    { departmentId: 4, departmentName: 'Administration', managerId: 1005 },
  ];

  readonly employees: DepartmentEmployee[] = [
    {
      employeeId: 1001,
      fullName: 'Aarav Sharma',
      username: 'aarav.sharma',
      email: 'aarav.sharma@example.com',
      departmentId: 1,
      role: 'EMPLOYEE',
      isActive: true,
    },
    {
      employeeId: 1002,
      fullName: 'Priya Patel',
      username: 'priya.patel',
      email: 'priya.patel@example.com',
      departmentId: 2,
      role: 'FINANCE_EXECUTIVE',
      isActive: true,
    },
    {
      employeeId: 1003,
      fullName: 'Noah Williams',
      username: 'noah.williams',
      email: 'noah.williams@example.com',
      departmentId: 1,
      role: 'MANAGER',
      isActive: true,
    },
    {
      employeeId: 1004,
      fullName: 'Mei Chen',
      username: 'mei.chen',
      email: 'mei.chen@example.com',
      departmentId: 1,
      role: 'EMPLOYEE',
      isActive: true,
    },
    {
      employeeId: 1005,
      fullName: 'Sofia Garcia',
      username: 'sofia.garcia',
      email: 'sofia.garcia@example.com',
      departmentId: 4,
      role: 'ADMIN',
      isActive: true,
    },
    {
      employeeId: 1006,
      fullName: 'Liam Johnson',
      username: 'liam.johnson',
      email: 'liam.johnson@example.com',
      departmentId: 2,
      role: 'MANAGER',
      isActive: true,
    },
  ];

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
