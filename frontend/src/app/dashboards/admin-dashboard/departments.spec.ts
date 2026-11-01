import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { routes } from '../../app.routes';
import { EmployeeAccount, EmployeeApiService } from '../../services/employee-api.service';
import { Departments } from './departments';

describe('Departments', () => {
  const employees: EmployeeAccount[] = [
    { employeeId: 1001, userId: 501, username: 'aarav.sharma', fullName: 'Aarav Sharma', email: 'aarav@example.com', departmentId: 1, departmentName: 'Engineering', createdAt: '', updatedAt: '', role: 'MANAGER', isActive: true },
    { employeeId: 1002, userId: 502, username: 'priya.patel', fullName: 'Priya Patel', email: 'priya@example.com', departmentId: 1, departmentName: 'Engineering', createdAt: '', updatedAt: '', role: 'EMPLOYEE', isActive: true },
    { employeeId: 1003, userId: 503, username: 'noah.williams', fullName: 'Noah Williams', email: 'noah@example.com', departmentId: 1, departmentName: 'Engineering', createdAt: '', updatedAt: '', role: 'EMPLOYEE', isActive: true },
    { employeeId: 1004, userId: 504, username: 'mei.chen', fullName: 'Mei Chen', email: 'mei@example.com', departmentId: 2, departmentName: 'Finance', createdAt: '', updatedAt: '', role: 'MANAGER', isActive: true },
  ];
  const departments = [
    { departmentId: 1, departmentName: 'Engineering', managerEmployeeId: 1001 },
    { departmentId: 2, departmentName: 'Finance', managerEmployeeId: 1004 },
    { departmentId: 3, departmentName: 'Operations', managerEmployeeId: null },
    { departmentId: 4, departmentName: 'Human Resources', managerEmployeeId: null },
  ];

  const assignDepartmentManager = vi.fn(
    (departmentId: number, managerEmployeeId: number | null) =>
      of({
        ...departments.find((department) => department.departmentId === departmentId)!,
        managerEmployeeId,
      }),
  );

  beforeEach(async () => {
    assignDepartmentManager.mockClear();
    await TestBed.configureTestingModule({
      imports: [Departments],
      providers: [
        provideRouter(routes),
        {
          provide: EmployeeApiService,
          useValue: {
            getDepartments: () => of(departments),
            refreshEmployees: () => of(employees),
            assignDepartmentManager,
            getErrorMessage: () => 'Request failed',
          },
        },
      ],
    }).compileComponents();
  });

  it('searches by department ID and name', () => {
    const fixture = TestBed.createComponent(Departments);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    component.searchText = '2';
    expect(component.filteredDepartments.map((department) => department.departmentId)).toEqual([2]);

    component.searchText = 'engineering';
    expect(component.filteredDepartments.map((department) => department.departmentId)).toEqual([1]);
  });

  it('filters by manager assignment and clears the filters', () => {
    const fixture = TestBed.createComponent(Departments);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    component.managerFilter = 'unassigned';
    expect(component.filteredDepartments.map((department) => department.departmentId)).toEqual([3, 4]);

    component.searchText = 'finance';
    component.clearFilters();
    expect(component.searchText).toBe('');
    expect(component.managerFilter).toBe('');
    expect(component.filteredDepartments).toHaveLength(4);
  });

  it('resolves manager details and employees in a department', () => {
    const fixture = TestBed.createComponent(Departments);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    const engineering = component.departments[0];
    expect(component.managerFor(engineering)?.fullName).toBe('Aarav Sharma');
    expect(component.employeesInDepartment(engineering.departmentId)).toHaveLength(3);

    const operations = component.departments[2];
    expect(component.managerFor(operations)).toBeNull();
    expect(component.employeesInDepartment(operations.departmentId)).toHaveLength(0);
  });

  it('saves a manager assignment and updates the department directory', () => {
    const fixture = TestBed.createComponent(Departments);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    const engineering = component.departments[0];

    component.viewDepartment(engineering);
    component.selectedManagerEmployeeId = null;
    component.assignManager(engineering);

    expect(assignDepartmentManager).toHaveBeenCalledWith(1, null);
    expect(engineering.managerEmployeeId).toBeNull();
    expect(component.managerFor(engineering)).toBeNull();
    expect(component.managerAssignmentMessage).toContain('saved');
  });
});
