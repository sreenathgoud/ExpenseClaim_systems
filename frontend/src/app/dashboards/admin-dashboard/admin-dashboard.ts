import { Component, inject } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { AuthenticationService } from '../../auth/authentication.service';

interface EmployeeAccount {
  employeeId: number;
  fullName: string;
  username: string;
  email: string;
  department: string;
  role: string;
  isActive: boolean;
}

@Component({
  standalone: true,
  imports: [RouterLink],
  selector: 'app-admin-dashboard',
  styleUrl: './admin-dashboard.css',
  templateUrl: './admin-dashboard.html',
})
export class AdminDashboard {
  private readonly authentication = inject(AuthenticationService);
  private readonly router = inject(Router);

  readonly sampleData = true;
  readonly totalDepartments = 4;

  readonly employees: EmployeeAccount[] = [
    {
      employeeId: 1001,
      fullName: 'Aarav Sharma',
      username: 'aarav.sharma',
      email: 'aarav.sharma@example.com',
      department: 'Engineering',
      role: 'EMPLOYEE',
      isActive: true,
    },
    {
      employeeId: 1002,
      fullName: 'Priya Patel',
      username: 'priya.patel',
      email: 'priya.patel@example.com',
      department: 'Finance',
      role: 'EMPLOYEE',
      isActive: true,
    },
    {
      employeeId: 1003,
      fullName: 'Noah Williams',
      username: 'noah.williams',
      email: 'noah.williams@example.com',
      department: 'Operations',
      role: 'EMPLOYEE',
      isActive: false,
    },
    {
      employeeId: 1004,
      fullName: 'Mei Chen',
      username: 'mei.chen',
      email: 'mei.chen@example.com',
      department: 'Engineering',
      role: 'EMPLOYEE',
      isActive: true,
    },
  ];

  get activeEmployees(): number {
    return this.employees.filter((employee) => employee.isActive).length;
  }

  get inactiveEmployees(): number {
    return this.employees.filter((employee) => !employee.isActive).length;
  }

  logout(): void {
    this.authentication.clearSession();
    void this.router.navigateByUrl('/');
  }
}
