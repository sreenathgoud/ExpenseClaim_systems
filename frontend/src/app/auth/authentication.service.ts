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

@Injectable({ providedIn: 'root' })
export class AuthenticationService {
  private readonly http = inject(HttpClient);
  private readonly tokenStorageKey = 'expense-claim.access-token';
  private readonly userIdStorageKey = 'expense-claim.user-id';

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
