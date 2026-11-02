import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { FormsModule, NgForm } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { TimeoutError, timeout } from 'rxjs';
import { AuthenticationService } from '../../auth/authentication.service';
import { EmployeeApiService, Department } from '../../services/employee-api.service';

@Component({
  standalone: true,
  imports: [FormsModule, RouterLink],
  selector: 'app-create-employee',
  styleUrl: './create-employee.css',
  templateUrl: './create-employee.html',
})
export class CreateEmployee implements OnInit {
  private readonly employeeApi = inject(EmployeeApiService);
  private readonly authentication = inject(AuthenticationService);
  private readonly router = inject(Router);
  private readonly changeDetector = inject(ChangeDetectorRef);

  username = '';
  password = '';
  confirmPassword = '';
  role: 'EMPLOYEE' | 'MANAGER' | 'FINANCE_EXECUTIVE' = 'EMPLOYEE';
  readonly accountStatus = 'Active';
  fullName = '';
  email = '';
  departmentId: number | null = null;
  departments: Department[] = [];
  isLoadingDepartments = false;
  departmentsError = '';
  isSubmitting = false;
  listRefreshError = '';
  feedbackMessage = '';
  isCreated = false;

  ngOnInit(): void {
    this.loadDepartments();
  }

  get passwordsDoNotMatch(): boolean {
    return this.confirmPassword.length > 0 && this.password !== this.confirmPassword;
  }

  createEmployee(form: NgForm): void {
    if (this.isSubmitting) return;

    const departmentId = this.departmentId;
    this.feedbackMessage = '';
    this.listRefreshError = '';
    this.isCreated = false;

    if (
      form.invalid ||
      !this.username.trim() ||
      this.password.trim().length < 8 ||
      this.password !== this.confirmPassword ||
      !this.fullName.trim() ||
      departmentId === null
    ) {
      form.control.markAllAsTouched();
      this.feedbackMessage = 'Please correct the highlighted fields before creating the account.';
      return;
    }

    this.isSubmitting = true;
    this.employeeApi
      .createEmployee({
        username: this.username.trim(),
        password: this.password,
        fullName: this.fullName.trim(),
        email: this.email.trim(),
        departmentId,
        role: this.role,
      })
      .subscribe({
        next: (employee) => {
          this.feedbackMessage = `Employee account for ${employee.username} was created successfully.`;
          this.isCreated = true;
          this.isSubmitting = false;
          this.resetAccountFields(form);
          this.changeDetector.markForCheck();
          this.employeeApi.refreshEmployees().subscribe({
            error: (error: unknown) => {
              this.listRefreshError = `The account was created, but the employee list could not refresh. ${this.employeeApi.getErrorMessage(error)}`;
              this.changeDetector.markForCheck();
            },
          });
        },
        error: (error: unknown) => {
          this.feedbackMessage = this.employeeApi.getErrorMessage(error);
          this.isCreated = false;
          this.isSubmitting = false;
          this.changeDetector.markForCheck();
        },
      });
  }

  resetForm(form: NgForm): void {
    this.feedbackMessage = '';
    this.isCreated = false;
    this.listRefreshError = '';
    this.resetAccountFields(form);
  }

  private loadDepartments(): void {
    this.isLoadingDepartments = true;
    this.departmentsError = '';
    this.employeeApi.getDepartments().pipe(timeout({ first: 15000 })).subscribe({
      next: (departments) => {
        this.departments = departments;
        this.isLoadingDepartments = false;
        this.changeDetector.markForCheck();
      },
      error: (error: unknown) => {
        this.departmentsError =
          error instanceof TimeoutError
            ? 'Loading departments took too long. Check your connection and try again.'
            : this.employeeApi.getErrorMessage(error);
        this.isLoadingDepartments = false;
        this.changeDetector.markForCheck();
      },
    });
  }

  retryLoadingDepartments(): void {
    if (!this.isLoadingDepartments) {
      this.loadDepartments();
    }
  }

  private resetAccountFields(form: NgForm): void {
    form.resetForm();
    this.username = '';
    this.password = '';
    this.confirmPassword = '';
    this.fullName = '';
    this.email = '';
    this.departmentId = null;
    this.role = 'EMPLOYEE';
  }

  logout(): void {
    this.authentication.clearSession();
    void this.router.navigateByUrl('/');
  }
}
