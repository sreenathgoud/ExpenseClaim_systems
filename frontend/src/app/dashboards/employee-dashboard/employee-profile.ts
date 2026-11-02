import { CommonModule, DatePipe } from '@angular/common';
import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { FormsModule, NgForm } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { AuthenticationService } from '../../auth/authentication.service';
import { EmployeeApiService } from '../../services/employee-api.service';

interface EmployeeProfileData {
  employeeId: number;
  username: string;
  fullName: string;
  email: string;
  department: string;
  departmentId: number;
  role: string;
  isActive: boolean;
  createdAt: string;
}

@Component({
  standalone: true,
  imports: [CommonModule, DatePipe, FormsModule, RouterLink],
  selector: 'app-employee-profile',
  styleUrl: './employee-profile.css',
  templateUrl: './employee-profile.html',
})
export class EmployeeProfile implements OnInit {
  private readonly employeeApi = inject(EmployeeApiService);
  private readonly authentication = inject(AuthenticationService);
  private readonly router = inject(Router);
  private readonly changeDetector = inject(ChangeDetectorRef);

  private originalProfile: EmployeeProfileData | null = null;
  profile: EmployeeProfileData | null = null;
  isLoading = true;
  isSaving = false;
  isEditing = false;
  loadError = '';
  saveMessage = '';

  ngOnInit(): void {
    forkJoin({
      employee: this.employeeApi.getCurrentEmployee(),
      user: this.employeeApi.getCurrentUser(),
    }).subscribe({
      next: ({ employee, user }) => {
        this.profile = {
          employeeId: employee.employeeId,
          username: employee.username,
          fullName: employee.fullName,
          email: employee.email,
          department: employee.departmentName,
          departmentId: employee.departmentId,
          role: user.role,
          isActive: user.active,
          createdAt: employee.createdAt,
        };
        this.originalProfile = { ...this.profile };
        this.isLoading = false;
        this.changeDetector.markForCheck();
      },
      error: (error: unknown) => {
        this.loadError = this.employeeApi.getErrorMessage(error);
        this.isLoading = false;
        this.changeDetector.markForCheck();
      },
    });
  }

  get initials(): string {
    return (this.profile?.fullName ?? '')
      .trim()
      .split(/\s+/)
      .filter(Boolean)
      .map((part) => part[0])
      .slice(0, 2)
      .join('')
      .toUpperCase();
  }

  startEditing(): void {
    this.isEditing = true;
    this.saveMessage = '';
  }

  saveChanges(form: NgForm): void {
    const profile = this.profile;
    if (!profile || this.isSaving) return;
    if (form.invalid) {
      form.control.markAllAsTouched();
      return;
    }

    this.isSaving = true;
    this.employeeApi
      .updateEmployee(profile.employeeId, {
        fullName: profile.fullName.trim(),
        email: profile.email.trim(),
        departmentId: profile.departmentId,
      })
      .subscribe({
        next: (updatedEmployee) => {
          profile.fullName = updatedEmployee.fullName;
          profile.email = updatedEmployee.email;
          this.originalProfile = { ...profile };
          this.isEditing = false;
          this.isSaving = false;
          this.saveMessage = 'Profile changes were saved.';
          this.changeDetector.markForCheck();
        },
        error: (error: unknown) => {
          this.isSaving = false;
          this.saveMessage = this.employeeApi.getErrorMessage(error);
          this.changeDetector.markForCheck();
        },
      });
  }

  cancelEditing(): void {
    if (this.originalProfile) this.profile = { ...this.originalProfile };
    this.isEditing = false;
    this.saveMessage = '';
  }

  logout(): void {
    this.authentication.clearSession();
    void this.router.navigateByUrl('/');
  }
}
