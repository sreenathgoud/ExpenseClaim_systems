import { CommonModule } from '@angular/common';
import { Component, DestroyRef, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { EmployeeAccount, EmployeeApiService } from '../../services/employee-api.service';
import { AuthenticationService } from '../../auth/authentication.service';

@Component({
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  selector: 'app-manage-employees',
  styleUrl: './manage-employees.css',
  templateUrl: './manage-employees.html',
})
export class ManageEmployees implements OnInit {
  private readonly employeeApi = inject(EmployeeApiService);
  private readonly authentication = inject(AuthenticationService);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  searchText = '';
  roleFilter: EmployeeAccount['role'] | '' = '';
  statusFilter: 'active' | 'inactive' | '' = '';
  selectedEmployee: EmployeeAccount | null = null;
  editingEmployeeId: number | null = null;
  editFullName = '';
  editEmail = '';
  actionMessage = '';
  employees: EmployeeAccount[] = [];
  isLoading = true;
  loadError = '';

  ngOnInit(): void {
    this.employeeApi.employees$
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((employees) => {
        if (employees) this.employees = employees;
      });
    this.refreshEmployees();
  }

  refreshEmployees(): void {
    this.isLoading = true;
    this.loadError = '';
    this.employeeApi.refreshEmployees().subscribe({
      next: () => (this.isLoading = false),
      error: (error: unknown) => {
        this.loadError = this.employeeApi.getErrorMessage(error);
        this.isLoading = false;
      },
    });
  }

  get filteredEmployees(): EmployeeAccount[] {
    const query = this.searchText.trim().toLowerCase();
    return this.employees.filter((employee) => {
      const matchesSearch =
        !query ||
        String(employee.employeeId).includes(query) ||
        employee.fullName.toLowerCase().includes(query) ||
        employee.username.toLowerCase().includes(query) ||
        employee.email.toLowerCase().includes(query);
      const matchesRole = !this.roleFilter || employee.role === this.roleFilter;
      const matchesStatus =
        !this.statusFilter ||
        (this.statusFilter === 'active' ? employee.isActive : !employee.isActive);
      return matchesSearch && matchesRole && matchesStatus;
    });
  }

  get activeEmployees(): number {
    return this.employees.filter((employee) => employee.isActive).length;
  }

  get inactiveEmployees(): number {
    return this.employees.filter((employee) => !employee.isActive).length;
  }

  viewEmployee(employee: EmployeeAccount): void {
    this.selectedEmployee = employee;
    this.editingEmployeeId = null;
    this.actionMessage = '';
  }

  closeDetails(): void {
    this.selectedEmployee = null;
    this.editingEmployeeId = null;
  }

  startEditing(employee: EmployeeAccount): void {
    this.selectedEmployee = employee;
    this.editingEmployeeId = employee.employeeId;
    this.editFullName = employee.fullName;
    this.editEmail = employee.email;
    this.actionMessage = '';
  }

  saveEmployeeChanges(): void {
    const employee = this.employees.find(
      (item) => item.employeeId === this.editingEmployeeId,
    );
    const fullName = this.editFullName.trim();
    const email = this.editEmail.trim();

    if (!employee || !fullName || !this.isValidEmail(email)) {
      this.actionMessage = 'Enter a full name and a valid email address.';
      return;
    }

    employee.fullName = fullName;
    employee.email = email;
    this.editingEmployeeId = null;
    this.selectedEmployee = employee;
    this.actionMessage = 'Changes are local to this page and have not been saved to UserService.';
  }

  cancelEditing(): void {
    this.editingEmployeeId = null;
    this.actionMessage = '';
  }

  toggleAccountStatus(employee: EmployeeAccount): void {
    employee.isActive = !employee.isActive;
    this.actionMessage = `Account status changed locally to ${employee.isActive ? 'Active' : 'Inactive'}; UserService was not updated.`;
  }

  clearFilters(): void {
    this.searchText = '';
    this.roleFilter = '';
    this.statusFilter = '';
  }

  private isValidEmail(email: string): boolean {
    return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email);
  }

  logout(): void {
    this.authentication.clearSession();
    void this.router.navigateByUrl('/');
  }
}
