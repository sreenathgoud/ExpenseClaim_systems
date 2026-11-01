import { CommonModule } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { AuthenticationService } from '../../auth/authentication.service';
import { EmployeeAccount, EmployeeApiService } from '../../services/employee-api.service';

@Component({
  standalone: true,
  imports: [CommonModule, RouterLink],
  selector: 'app-admin-dashboard',
  styleUrl: './admin-dashboard.css',
  templateUrl: './admin-dashboard.html',
})
export class AdminDashboard implements OnInit {
  private readonly authentication = inject(AuthenticationService);
  private readonly router = inject(Router);
  private readonly employeeApi = inject(EmployeeApiService);

  employees: EmployeeAccount[] = [];
  totalDepartments = 0;
  loadError = '';

  ngOnInit(): void {
    this.employeeApi.getDepartments().subscribe({
      next: (departments) => (this.totalDepartments = departments.length),
      error: (error: unknown) => {
        this.loadError = this.employeeApi.getErrorMessage(error);
      },
    });
    this.employeeApi.refreshEmployees().subscribe({
      next: (employees) => (this.employees = employees),
      error: (error: unknown) => {
        this.loadError = this.employeeApi.getErrorMessage(error);
      },
    });
  }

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
