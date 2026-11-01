import { Component } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule, NgForm } from '@angular/forms';
import { RouterLink } from '@angular/router';

interface EmployeeProfileData {
  employeeId: number;
  username: string;
  fullName: string;
  email: string;
  department: string;
  role: string;
  isActive: boolean;
  createdAt: string;
}

@Component({
  standalone: true,
  imports: [DatePipe, FormsModule, RouterLink],
  selector: 'app-employee-profile',
  styleUrl: './employee-profile.css',
  templateUrl: './employee-profile.html',
})
export class EmployeeProfile {
  readonly sampleData = true;
  private readonly originalProfile: EmployeeProfileData = {
    employeeId: 2042,
    username: 'jane.doe',
    fullName: 'Jane Doe',
    email: 'jane.doe@example.com',
    department: 'Finance',
    role: 'EMPLOYEE',
    isActive: true,
    createdAt: '2025-03-14T09:00:00',
  };

  profile: EmployeeProfileData = { ...this.originalProfile };
  isEditing = false;
  saveMessage = '';

  get initials(): string {
    return this.profile.fullName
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
    if (form.invalid) {
      form.control.markAllAsTouched();
      return;
    }

    this.profile.fullName = this.profile.fullName.trim();
    this.profile.email = this.profile.email.trim();
    this.isEditing = false;
    this.saveMessage = 'Profile changes saved in this preview. Backend integration is not connected.';
  }

  cancelEditing(): void {
    this.profile = { ...this.originalProfile };
    this.isEditing = false;
    this.saveMessage = '';
  }
}
