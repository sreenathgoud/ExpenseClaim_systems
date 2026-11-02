import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Observable, tap } from 'rxjs';

export const API_GATEWAY_BASE_URL = '';

export type BackendRole = 'ADMIN' | 'EMPLOYEE' | 'MANAGER' | 'FINANCE_EXECUTIVE';

export interface LoginRequest {
  username: string;
  password: string;
}

export interface LoginResponse {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
  userId: number;
  username: string;
  role: BackendRole;
}

export interface PasswordChangeRequest {
  currentPassword: string;
  newPassword: string;
}

@Injectable({ providedIn: 'root' })
export class AuthenticationService {
  private readonly http = inject(HttpClient);
  private readonly tokenStorageKey = 'expense-claim.access-token';
  private readonly userIdStorageKey = 'expense-claim.user-id';
  private readonly expiredSessionStorageKey = 'expense-claim.session-expired';

  login(credentials: LoginRequest): Observable<LoginResponse> {
    return this.http
      .post<LoginResponse>(`${API_GATEWAY_BASE_URL}/api/auth/login`, credentials)
      .pipe(
        tap((response) => {
          if (!response.accessToken || response.tokenType.toLowerCase() !== 'bearer') {
            throw new Error('The authentication service returned an invalid token response.');
          }
          sessionStorage.setItem(this.tokenStorageKey, response.accessToken);
          sessionStorage.setItem(this.userIdStorageKey, String(response.userId));
        }),
      );
  }

  changePassword(request: PasswordChangeRequest): Observable<void> {
    return this.http.put<void>(`${API_GATEWAY_BASE_URL}/api/users/me/password`, request);
  }

  getPasswordChangeErrorMessage(error: unknown): string {
    if (!(error instanceof HttpErrorResponse)) {
      return 'Password could not be changed. Please try again.';
    }

    if (error.status === 0) {
      return 'The user service is unavailable. Please try again shortly.';
    }
    if (error.status === 401) {
      return 'Your session has expired. Sign in again to change your password.';
    }

    const body: unknown = error.error;
    if (typeof body === 'string' && body.trim() && !body.trim().startsWith('<')) {
      return body;
    }
    if (body && typeof body === 'object') {
      if ('detail' in body && typeof body.detail === 'string' && body.detail.trim()) {
        return body.detail;
      }
      if ('message' in body && typeof body.message === 'string' && body.message.trim()) {
        return body.message;
      }
    }

    if (error.status === 400) {
      return 'The current password is incorrect or the new password does not meet the requirements.';
    }
    return 'Password could not be changed. Please try again.';
  }

  getAccessToken(): string | null {
    return sessionStorage.getItem(this.tokenStorageKey);
  }

  getUserId(): number | null {
    const userId = Number(sessionStorage.getItem(this.userIdStorageKey));
    return Number.isSafeInteger(userId) && userId > 0 ? userId : null;
  }

  clearSession(): void {
    sessionStorage.removeItem(this.tokenStorageKey);
    sessionStorage.removeItem(this.userIdStorageKey);
  }

  markSessionExpired(): void {
    sessionStorage.setItem(this.expiredSessionStorageKey, 'true');
  }

  consumeSessionExpired(): boolean {
    const wasExpired = sessionStorage.getItem(this.expiredSessionStorageKey) === 'true';
    sessionStorage.removeItem(this.expiredSessionStorageKey);
    return wasExpired;
  }

  getLoginErrorMessage(error: unknown): string {
    if (!(error instanceof HttpErrorResponse)) {
      return 'Login could not be completed. Please try again.';
    }
    if (error.status === 0) {
      return 'The authentication service is unavailable. Please try again shortly.';
    }
    if (error.status === 400) {
      return 'Enter your username and password.';
    }
    if (error.status === 401) {
      return 'The username or password is incorrect.';
    }
    return 'Login could not be completed. Please try again.';
  }
}
