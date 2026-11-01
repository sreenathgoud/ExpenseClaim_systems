import { TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { NgForm } from '@angular/forms';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { routes } from '../../app.routes';
import { AuthenticationService } from '../../auth/authentication.service';
import { EmployeeApiService } from '../../services/employee-api.service';
import { CreateEmployee } from './create-employee';

describe('CreateEmployee', () => {
  const employeeApi = {
    getDepartments: vi.fn(() => of([
      { departmentId: 1, departmentName: 'Finance', managerEmployeeId: null },
    ])),
    createEmployee: vi.fn(() => of({
      employeeId: 11,
      userId: 21,
      username: 'test-manager',
      fullName: 'Test Manager',
      email: 'manager@example.com',
      departmentId: 1,
      departmentName: 'Finance',
      createdAt: '',
      updatedAt: '',
    })),
    refreshEmployees: vi.fn(() => of([])),
    getErrorMessage: vi.fn(() => 'Request failed'),
  };

  beforeEach(async () => {
    employeeApi.getDepartments.mockClear();
    employeeApi.createEmployee.mockClear();
    employeeApi.refreshEmployees.mockClear();
    await TestBed.configureTestingModule({
      imports: [CreateEmployee],
      providers: [
        provideRouter(routes),
        { provide: EmployeeApiService, useValue: employeeApi },
        { provide: AuthenticationService, useValue: { clearSession: vi.fn() } },
      ],
    }).compileComponents();
  });

  it('creates a manager account with its selected role and department', () => {
    const fixture = TestBed.createComponent(CreateEmployee);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    component.username = 'test-manager';
    component.password = 'secure-password';
    component.confirmPassword = 'secure-password';
    component.fullName = 'Test Manager';
    component.email = 'manager@example.com';
    component.departmentId = 1;
    component.role = 'MANAGER';
    fixture.detectChanges();

    const form = fixture.debugElement.query(By.directive(NgForm)).injector.get(NgForm);
    component.createEmployee(form);

    expect(employeeApi.createEmployee).toHaveBeenCalledWith({
      username: 'test-manager',
      password: 'secure-password',
      fullName: 'Test Manager',
      email: 'manager@example.com',
      departmentId: 1,
      role: 'MANAGER',
    });
  });
});
