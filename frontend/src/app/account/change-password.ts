import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { AuthenticationService } from '../auth/authentication.service';

@Component({
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  selector: 'app-change-password',
  styleUrl: './change-password.css',
  templateUrl: './change-password.html',
})
export class ChangePassword {
  private readonly authentication = inject(AuthenticationService);
  private readonly route = inject(ActivatedRoute);

  readonly returnUrl = this.getSafeReturnUrl();
  currentPassword = '';
  newPassword = '';
  confirmPassword = '';
  isSaving = false;
  errorMessage = '';
  successMessage = '';

  private getSafeReturnUrl(): string {
    const returnUrl = this.route.snapshot.queryParamMap.get('returnUrl');
    return returnUrl?.startsWith('/') && !returnUrl.startsWith('//') ? returnUrl : '/';
  }

  get passwordsDoNotMatch(): boolean {
    return this.confirmPassword.length > 0 && this.newPassword !== this.confirmPassword;
  }

  submitPasswordChange(): void {
    this.errorMessage = '';
    this.successMessage = '';

    if (!this.currentPassword || this.newPassword.length < 8) {
      this.errorMessage = 'Enter your current password and a new password with at least 8 characters.';
      return;
    }
    if (this.newPassword !== this.confirmPassword) {
      this.errorMessage = 'The new passwords do not match.';
      return;
    }
    if (this.isSaving) return;

    this.isSaving = true;
    this.authentication
      .changePassword({
        currentPassword: this.currentPassword,
        newPassword: this.newPassword,
      })
      .subscribe({
        next: () => {
          this.currentPassword = '';
          this.newPassword = '';
          this.confirmPassword = '';
          this.successMessage = 'Your password has been changed.';
          this.isSaving = false;
        },
        error: (error: unknown) => {
          this.errorMessage = this.authentication.getPasswordChangeErrorMessage(error);
          this.isSaving = false;
        },
      });
  }
}
