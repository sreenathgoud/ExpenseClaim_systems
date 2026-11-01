import { Departments } from './departments';

describe('Departments', () => {
  let component: Departments;

  beforeEach(() => {
    component = new Departments();
  });

  it('searches by department ID and name', () => {
    component.searchText = '2';
    expect(component.filteredDepartments.map((department) => department.departmentId)).toEqual([2]);

    component.searchText = 'engineering';
    expect(component.filteredDepartments.map((department) => department.departmentId)).toEqual([1]);
  });

  it('filters by manager assignment and clears the filters', () => {
    component.managerFilter = 'unassigned';
    expect(component.filteredDepartments.map((department) => department.departmentId)).toEqual([3]);

    component.searchText = 'finance';
    component.clearFilters();
    expect(component.searchText).toBe('');
    expect(component.managerFilter).toBe('');
    expect(component.filteredDepartments).toHaveLength(4);
  });

  it('resolves manager details and employees in a department', () => {
    const engineering = component.departments[0];
    expect(component.managerFor(engineering)?.fullName).toBe('Noah Williams');
    expect(component.employeesInDepartment(engineering.departmentId)).toHaveLength(3);

    const operations = component.departments[2];
    expect(component.managerFor(operations)).toBeNull();
    expect(component.employeesInDepartment(operations.departmentId)).toHaveLength(0);
  });
});
