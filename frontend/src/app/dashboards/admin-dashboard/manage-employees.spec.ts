import { ManageEmployees } from './manage-employees';

describe('ManageEmployees', () => {
  let component: ManageEmployees;

  beforeEach(() => {
    component = new ManageEmployees();
  });

  it('filters employees by identifier, name, username, and email', () => {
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

  it('updates sample account status and summary counts', () => {
    const employee = component.employees[0];
    component.toggleAccountStatus(employee);

    expect(employee.isActive).toBe(false);
    expect(component.activeEmployees).toBe(3);
    expect(component.inactiveEmployees).toBe(2);
    expect(component.actionMessage).toContain('deactivated');
  });

  it('allows valid sample edits and rejects invalid email addresses', () => {
    const employee = component.employees[0];
    component.startEditing(employee);
    component.editFullName = 'Updated Name';
    component.editEmail = 'not-an-email';
    component.saveEmployeeChanges();
    expect(employee.fullName).toBe('Aarav Sharma');
    expect(component.actionMessage).toContain('valid email');

    component.editEmail = 'updated@example.com';
    component.saveEmployeeChanges();
    expect(employee.fullName).toBe('Updated Name');
    expect(employee.email).toBe('updated@example.com');
    expect(component.editingEmployeeId).toBeNull();
  });
});
