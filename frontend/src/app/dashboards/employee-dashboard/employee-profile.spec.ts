import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Subject } from 'rxjs';
import { AuthenticationService } from '../../auth/authentication.service';
import { EmployeeApiService, EmployeeResponse, UserResponse } from '../../services/employee-api.service';
import { EmployeeProfile } from './employee-profile';

describe('EmployeeProfile', () => {
  it('renders profile details after asynchronous API responses complete', async () => {
    const employeeResponse = new Subject<EmployeeResponse>();
    const userResponse = new Subject<UserResponse>();
    TestBed.configureTestingModule({
      imports: [EmployeeProfile],
      providers: [
        provideRouter([]),
        {
          provide: EmployeeApiService,
          useValue: {
            getCurrentEmployee: () => employeeResponse,
            getCurrentUser: () => userResponse,
            getErrorMessage: () => 'Request failed',
          },
        },
        { provide: AuthenticationService, useValue: { clearSession: vi.fn() } },
      ],
    });

    const fixture = TestBed.createComponent(EmployeeProfile);
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Loading your profile');

    employeeResponse.next({
      employeeId: 401,
      userId: 21,
      username: 'employee1',
      fullName: 'Test Employee',
      email: 'employee@example.com',
      departmentId: 2,
      departmentName: 'HR',
      createdAt: '2026-10-28T09:00:00',
      updatedAt: '2026-10-28T09:00:00',
    });
    employeeResponse.complete();
    userResponse.next({
      userId: 21,
      username: 'employee2',
      role: 'EMPLOYEE',
      active: true,
      createdAt: '2026-10-28T09:00:00',
      updatedAt: '2026-10-28T09:00:00',
    });
    userResponse.complete();
    await fixture.whenStable();

    expect(fixture.componentInstance.isLoading).toBe(false);
    expect(fixture.nativeElement.textContent).toContain('Test Employee');
    expect(fixture.nativeElement.textContent).toContain('HR');
    expect(fixture.componentInstance.profile?.username).toBe('employee1');
    expect(fixture.nativeElement.textContent).not.toContain('Loading your profile');
  });
});
