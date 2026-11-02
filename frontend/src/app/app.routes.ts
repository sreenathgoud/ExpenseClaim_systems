import { Routes } from '@angular/router';
import { EmployeeDashboard } from './dashboards/employee-dashboard/employee-dashboard';

export const routes: Routes = [
  {
    path: '',
    loadComponent: () =>
      import('./login/login').then((component) => component.Login),
    pathMatch: 'full',
  },
  {
    path: 'admin-dashboard',
    loadComponent: () =>
      import('./dashboards/admin-dashboard/admin-dashboard').then(
        (component) => component.AdminDashboard,
      )
  },
  {
    path: 'admin/manage-employees',
    loadComponent: () =>
      import('./dashboards/admin-dashboard/manage-employees').then(
        (component) => component.ManageEmployees,
      )
  },
  {
    path: 'admin/create-employee',
    loadComponent: () =>
      import('./dashboards/admin-dashboard/create-employee').then(
        (component) => component.CreateEmployee,
      )
  },
  {
    path: 'admin/departments',
    loadComponent: () =>
      import('./dashboards/admin-dashboard/departments').then(
        (component) => component.Departments,
      )
  },
  {
    path: 'employee-dashboard',
    component: EmployeeDashboard
  },
  {
    path: 'manager-dashboard',
    loadComponent: () =>
      import('./dashboards/manager-dashboard/manager-dashboard').then(
        (component) => component.ManagerDashboard,
      )
  },
  {
    path: 'manager/pending-claims',
    loadComponent: () =>
      import('./dashboards/manager-dashboard/pending-claims').then(
        (component) => component.PendingClaims,
      )
  },
  {
    path: 'manager/claim-details/:claimId',
    loadComponent: () =>
      import('./dashboards/manager-dashboard/claim-details').then(
        (component) => component.ClaimDetails,
      )
  },
  {
    path: 'manager/approval-history',
    loadComponent: () =>
      import('./dashboards/manager-dashboard/approval-history').then(
        (component) => component.ApprovalHistory,
      )
  },
  {
    path: 'finance-dashboard',
    loadComponent: () =>
      import('./dashboards/finance-dashboard/finance-dashboard').then(
        (component) => component.FinanceDashboard,
      )
  },
  {
    path: 'finance/verify-claims',
    loadComponent: () =>
      import('./dashboards/finance-dashboard/verify-claims').then(
        (component) => component.VerifyClaims,
      )
  },
  {
    path: 'finance/reimbursement-details/:reimbursementId',
    loadComponent: () =>
      import('./dashboards/finance-dashboard/reimbursement-details').then(
        (component) => component.ReimbursementDetails,
      )
  },
  {
    path: 'finance/payment-history',
    loadComponent: () =>
      import('./dashboards/finance-dashboard/payment-history').then(
        (component) => component.PaymentHistory,
      )
  },
  {
    path: 'submit-expense',
    loadComponent: () =>
      import('./dashboards/employee-dashboard/submit-expense').then(
        (component) => component.SubmitExpense,
      )
  },
  {
    path: 'my-claims',
    loadComponent: () =>
      import('./dashboards/employee-dashboard/my-claims').then(
        (component) => component.MyClaims,
      )
  },
  {
    path: 'employee-profile',
    loadComponent: () =>
      import('./dashboards/employee-dashboard/employee-profile').then(
        (component) => component.EmployeeProfile,
      )
  },
  {
    path: 'change-password',
    loadComponent: () =>
      import('./account/change-password').then(
        (component) => component.ChangePassword,
      )
  },
  {
    path: '**',
    redirectTo: '',
  },
];
