import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { finalize } from 'rxjs';
import { AuthenticationService, BackendRole } from '../auth/authentication.service';

@Component({
  standalone: true,
  selector: 'app-login',
  imports: [FormsModule],
  templateUrl: './login.html',
})
export class Login implements OnInit {
  private readonly authentication = inject(AuthenticationService);
  private readonly router = inject(Router);

  username = '';
  password = '';
  isSubmitting = false;
  errorMessage = '';

  ngOnInit(): void {
    if (this.authentication.consumeSessionExpired()) {
      this.errorMessage = 'Your session expired. Sign in again to continue.';
    }
  }

  login(): void {
    if (this.isSubmitting) return;

    this.errorMessage = '';
    this.isSubmitting = true;

    this.authentication
      .login({ username: this.username.trim(), password: this.password })
      .pipe(finalize(() => (this.isSubmitting = false)))
      .subscribe({
        next: (response) => {
          const destination = this.dashboardFor(response.role);
          if (!destination) {
            this.authentication.clearSession();
            this.errorMessage = 'Your account role does not have a configured dashboard.';
            return;
          }
          void this.router.navigateByUrl(destination);
        },
        error: (error: unknown) => {
          this.errorMessage = this.authentication.getLoginErrorMessage(error);
        },
      });
  }

  private dashboardFor(role: BackendRole): string | null {
    switch (role) {
      case 'ADMIN':
        return '/admin-dashboard';
      case 'EMPLOYEE':
        return '/employee-dashboard';
      case 'MANAGER':
        return '/manager-dashboard';
      case 'FINANCE_EXECUTIVE':
        return '/finance-dashboard';
      default:
        return null;
    }
  }
}
