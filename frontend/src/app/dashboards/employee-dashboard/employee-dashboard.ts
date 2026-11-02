import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { catchError, forkJoin, map, of, switchMap, throwError } from 'rxjs';
import { AuthenticationService } from '../../auth/authentication.service';
import { EmployeeApiService } from '../../services/employee-api.service';
import { ExpenseClaim, WorkflowApiService } from '../../services/workflow-api.service';

type DashboardClaim = ExpenseClaim;

@Component({
  standalone: true,
  imports: [CommonModule, RouterLink],
  selector: 'app-employee-dashboard',
  styleUrl: './employee-dashboard.css',
  templateUrl: './employee-dashboard.html',
})
export class EmployeeDashboard implements OnInit {
  private readonly employeeApi = inject(EmployeeApiService);
  private readonly workflowApi = inject(WorkflowApiService);
  private readonly authentication = inject(AuthenticationService);
  private readonly router = inject(Router);
  private readonly changeDetector = inject(ChangeDetectorRef);

  claims: DashboardClaim[] = [];
  isLoading = true;
  loadError = '';

  ngOnInit(): void {
    this.employeeApi
      .getCurrentEmployee()
      .pipe(
        switchMap((employee) =>
          this.workflowApi.getEmployeeClaims(employee.employeeId).pipe(
            switchMap((claims) =>
              claims.length === 0
                ? of([])
                : forkJoin(
                    claims.map((claim) =>
                      this.workflowApi.getCurrentApproval(claim.claimId).pipe(
                        map((approval) => ({ ...claim, status: approval.decision })),
                        catchError((error: unknown) =>
                          error instanceof HttpErrorResponse && error.status === 404
                            ? of(claim)
                            : throwError(() => error),
                        ),
                      ),
                    ),
                  ),
            ),
          ),
        ),
      )
      .subscribe({
        next: (claims) => {
          this.claims = claims;
          this.isLoading = false;
          this.changeDetector.markForCheck();
        },
        error: (error: unknown) => {
          this.loadError = this.workflowApi.getErrorMessage(error);
          this.isLoading = false;
          this.changeDetector.markForCheck();
        },
      });
  }

  get pendingClaims(): number {
    return this.claims.filter((claim) =>
      ['SUBMITTED', 'UNDER_REVIEW'].includes(claim.status),
    ).length;
  }

  get approvedClaims(): number {
    return this.claims.filter((claim) => claim.status === 'APPROVED').length;
  }

  get rejectedClaims(): number {
    return this.claims.filter((claim) => claim.status === 'REJECTED').length;
  }

  get recentClaims(): DashboardClaim[] {
    return [...this.claims]
      .sort((left, right) => (right.submittedAt ?? right.createdAt).localeCompare(left.submittedAt ?? left.createdAt))
      .slice(0, 5);
  }

  logout(): void {
    this.authentication.clearSession();
    void this.router.navigateByUrl('/');
  }
}
