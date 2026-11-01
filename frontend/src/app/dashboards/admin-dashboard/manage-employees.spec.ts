import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Observable, of } from 'rxjs';
import { vi } from 'vitest';
import { AuthenticationService } from '../../auth/authentication.service';
import { routes } from '../../app.routes';
import { EmployeeAccount, EmployeeApiService } from '../../services/employee-api.service';
import { ManageEmployees } from './manage-employees';

describe('ManageEmployees', () => {
  let employees: EmployeeAccount[];
  let employeeApi: {
    employees$: Observable<EmployeeAccount[]>;
    refreshEmployees: ReturnType<typeof vi.fn>;
    updateEmployee: ReturnType<typeof vi.fn>;
    updateUserAccess: ReturnType<typeof vi.fn>;
    getErrorMessage: ReturnType<typeof vi.fn>;
  };

  beforeEach(async () => {
    employees = [
      { employeeId: 1001, userId: 501, username: 'aarav.sharma', fullName: 'Aarav Sharma', email: 'aarav.sharma@example.com', departmentId: 1, departmentName: 'Engineering', createdAt: '', updatedAt: '', role: 'EMPLOYEE', isActive: true },
      { employeeId: 1002, userId: 502, username: 'priya.patel', fullName: 'Priya Patel', email: 'priya.patel@example.com', departmentId: 1, departmentName: 'Engineering', createdAt: '', updatedAt: '', role: 'EMPLOYEE', isActive: true },
      { employeeId: 1003, userId: 503, username: 'noah.williams', fullName: 'Noah Williams', email: 'noah.williams@example.com', departmentId: 2, departmentName: 'Finance', createdAt: '', updatedAt: '', role: 'MANAGER', isActive: false },
      { employeeId: 1004, userId: 504, username: 'mei.chen', fullName: 'Mei Chen', email: 'mei.chen@example.com', departmentId: 2, departmentName: 'Finance', createdAt: '', updatedAt: '', role: 'FINANCE_EXECUTIVE', isActive: true },
      { employeeId: 1005, userId: 505, username: 'sofia.garcia', fullName: 'Sofia Garcia', email: 'sofia.garcia@example.com', departmentId: 3, departmentName: 'Operations', createdAt: '', updatedAt: '', role: 'EMPLOYEE', isActive: true },
    ];
    employeeApi = {
      employees$: of(employees),
      refreshEmployees: vi.fn(() => of(employees)),
      updateEmployee: vi.fn((employeeId: number, request: { fullName: string; email: string }) =>
        of({ ...employees.find((employee) => employee.employeeId === employeeId)!, ...request }),
      ),
      updateUserAccess: vi.fn((userId: number, request: { role: EmployeeAccount['role']; active: boolean }) =>
        of({ userId, username: '', createdAt: '', updatedAt: '', ...request }),
      ),
      getErrorMessage: vi.fn(() => 'Request failed'),
    };
    await TestBed.configureTestingModule({
      imports: [ManageEmployees],
      providers: [
        provideRouter(routes),
        { provide: EmployeeApiService, useValue: employeeApi },
        { provide: AuthenticationService, useValue: { clearSession: vi.fn() } },
      ],
    }).compileComponents();
  });

  it('renders employee accounts after the API request completes', () => {
    const fixture = TestBed.createComponent(ManageEmployees);
    fixture.detectChanges();

    expect(fixture.componentInstance.isLoading).toBe(false);
    expect(fixture.nativeElement.textContent).toContain('Aarav Sharma');
    expect(fixture.nativeElement.textContent).not.toContain('Loading employee accounts');
  });

  it('filters employees by identifier, name, username, and email', () => {
    const fixture = TestBed.createComponent(ManageEmployees);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    component.searchText = '1002';
    expect(component.filteredEmployees.map((employee) => employee.employeeId)).toEqual([1002]);

    component.searchText = 'noah';
    expect(component.filteredEmployees.map((employee) => employee.employeeId)).toEqual([1003]);

    component.searchText = 'mei.chen';
    expect(component.filteredEmployees.map((employee) => employee.employeeId)).toEqual([1004]);

    component.searchText = 'sofia.garcia@example.com';
    expect(component.filteredEmployees.map((employee) => employee.employeeId)).toEqual([1005]);
  });

  it('filters by role and account status and clears all filters', () => {
    const fixture = TestBed.createComponent(ManageEmployees);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    component.roleFilter = 'MANAGER';
    expect(component.filteredEmployees.map((employee) => employee.employeeId)).toEqual([1003]);

    component.roleFilter = '';
    component.statusFilter = 'inactive';
    expect(component.filteredEmployees.map((employee) => employee.employeeId)).toEqual([1003]);

    component.searchText = 'nobody';
    component.roleFilter = 'ADMIN';
    component.clearFilters();
    expect(component.searchText).toBe('');
    expect(component.roleFilter).toBe('');
    expect(component.statusFilter).toBe('');
    expect(component.filteredEmployees).toHaveLength(5);
  });

  it('updates account status through the API and refreshes summary counts', () => {
    const fixture = TestBed.createComponent(ManageEmployees);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    const employee = component.employees[0];
    component.toggleAccountStatus(employee);

    expect(employeeApi.updateUserAccess).toHaveBeenCalledWith(501, {
      role: 'EMPLOYEE',
      active: false,
    });
    expect(employee.isActive).toBe(false);
    expect(component.activeEmployees).toBe(3);
    expect(component.inactiveEmployees).toBe(2);
    expect(component.actionMessage).toContain('Inactive');
  });

  it('assigns a manager or finance role while preserving account status', () => {
    const fixture = TestBed.createComponent(ManageEmployees);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    const employee = component.employees[0];

    component.viewEmployee(employee);
    component.selectedRole = 'MANAGER';
    component.updateEmployeeRole(employee);

    expect(employeeApi.updateUserAccess).toHaveBeenCalledWith(501, {
      role: 'MANAGER',
      active: true,
    });
    expect(employee.role).toBe('MANAGER');
    expect(component.actionMessage).toContain('MANAGER');
  });

  it('allows valid API-backed edits and rejects invalid email addresses', () => {
    const fixture = TestBed.createComponent(ManageEmployees);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    const employee = component.employees[0];
    component.startEditing(employee);
    component.editFullName = 'Updated Name';
    component.editEmail = 'not-an-email';
    component.saveEmployeeChanges();
    expect(employee.fullName).toBe('Aarav Sharma');
    expect(component.actionMessage).toContain('valid email');

    component.editEmail = 'updated@example.com';
    component.saveEmployeeChanges();
    expect(employeeApi.updateEmployee).toHaveBeenCalledWith(1001, {
      fullName: 'Updated Name',
      email: 'updated@example.com',
      departmentId: 1,
    });
    expect(employee.fullName).toBe('Updated Name');
    expect(employee.email).toBe('updated@example.com');
    expect(component.editingEmployeeId).toBeNull();
  });
});
