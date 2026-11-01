import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { BehaviorSubject, Observable, forkJoin, map, tap } from 'rxjs';
import { API_GATEWAY_BASE_URL, BackendRole } from '../auth/authentication.service';

export interface Department {
  departmentId: number;
  departmentName: string;
}

export interface CreateEmployeeAccountRequest {
  username: string;
  password: string;
  fullName: string;
  email: string;
  departmentId: number;
}

export interface EmployeeResponse {
  employeeId: number;
  userId: number;
  username: string;
  fullName: string;
  email: string;
  departmentId: number;
  departmentName: string;
  createdAt: string;
  updatedAt: string;
}

export interface UserResponse {
  userId: number;
  username: string;
  role: BackendRole;
  active: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface EmployeeAccount extends EmployeeResponse {
  role: BackendRole;
  isActive: boolean;
}

@Injectable({ providedIn: 'root' })
export class EmployeeApiService {
  private readonly http = inject(HttpClient);
  private readonly employeesSubject = new BehaviorSubject<EmployeeAccount[] | null>(null);
  readonly employees$ = this.employeesSubject.asObservable();

  getDepartments(): Observable<Department[]> {
    return this.http.get<Department[]>(`${API_GATEWAY_BASE_URL}/api/departments`);
  }

  createEmployee(request: CreateEmployeeAccountRequest): Observable<EmployeeResponse> {
    return this.http.post<EmployeeResponse>(`${API_GATEWAY_BASE_URL}/api/employees`, request);
  }

  refreshEmployees(): Observable<EmployeeAccount[]> {
    return forkJoin({
      employees: this.http.get<EmployeeResponse[]>(`${API_GATEWAY_BASE_URL}/api/employees`),
      users: this.http.get<UserResponse[]>(`${API_GATEWAY_BASE_URL}/api/users`),
    }).pipe(
      map(({ employees, users }) => {
        const usersById = new Map(users.map((user) => [user.userId, user]));
        return employees.map((employee) => {
          const user = usersById.get(employee.userId);
          return {
            ...employee,
            role: user?.role ?? 'EMPLOYEE',
            isActive: user?.active ?? true,
          };
        });
      }),
      tap((employees) => this.employeesSubject.next(employees)),
    );
  }

  getErrorMessage(error: unknown): string {
    if (!(error instanceof HttpErrorResponse)) {
      return 'The request could not be completed. Please try again.';
    }

    const detail = this.problemDetail(error);
    if (detail) return detail;

    switch (error.status) {
      case 0:
        return 'UserService is unavailable. Check that the API Gateway and UserService are running.';
      case 401:
        return 'Your session has expired. Sign in again to continue.';
      case 403:
        return 'Only an administrator can create employee accounts.';
      case 400:
        return 'The employee details did not pass server validation. Check the form and try again.';
      case 404:
        return 'The selected department was not found. Refresh departments and try again.';
      case 409:
        return 'The username or email address is already in use.';
      default:
        return 'The employee request failed. Please try again.';
    }
  }

  private problemDetail(error: HttpErrorResponse): string | null {
    const body: unknown = error.error;
    if (typeof body === 'string' && body.trim()) return body;
    if (body && typeof body === 'object' && 'detail' in body) {
      const detail = (body as { detail?: unknown }).detail;
      if (typeof detail === 'string' && detail.trim()) return detail;
    }
    return null;
  }
}
