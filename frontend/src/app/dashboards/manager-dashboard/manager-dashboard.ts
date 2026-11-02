import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { catchError, forkJoin, map, of, switchMap, throwError } from 'rxjs';
import { AuthenticationService } from '../../auth/authentication.service';
import { ExpenseClaim, WorkflowApiService } from '../../services/workflow-api.service';

interface ManagerClaim extends ExpenseClaim {
  employeeName: string;
}

@Component({
  standalone: true,
  imports: [CommonModule, RouterLink],
  selector: 'app-manager-dashboard',
  styleUrl: './manager-dashboard.css',
  templateUrl: './manager-dashboard.html',
})
export class ManagerDashboard implements OnInit {
  readonly authentication = inject(AuthenticationService);
  private readonly workflowApi = inject(WorkflowApiService);
  private readonly changeDetector = inject(ChangeDetectorRef);

  claims: ManagerClaim[] = [];
  selectedClaim: ManagerClaim | null = null;
  isLoading = true;
  loadError = '';

  ngOnInit(): void {
    this.workflowApi
      .getManagerClaims()
      .pipe(
      map((claims) =>
        claims.filter((claim) =>
          ['SUBMITTED', 'APPROVED', 'REJECTED'].includes(claim.status),
        ),
      ),
      switchMap((claims) =>
        claims.length === 0 ? of([]) : forkJoin(claims.map((claim) => this.withDecision(claim))),
      ),
      )
      .subscribe({
      next: (claims) => {
        this.claims = claims;
        this.isLoading = false;
        this.changeDetector.markForCheck();
      },
      error: (error: unknown) => {
        this.loadError = error instanceof HttpErrorResponse && error.status === 403
          ? 'This manager account is not assigned to its department. An administrator must open Admin Portal > Departments > View Details, select this active manager, and save the assignment. Then sign out and sign in again. To approve a claim afterward, open Pending Claims > View Claim Details > Approve Claim.'
          : this.workflowApi.getErrorMessage(error);
        this.isLoading = false;
        this.changeDetector.markForCheck();
      },
      });
  }

  get pendingClaims(): ManagerClaim[] {
    return this.claims.filter((claim) => claim.status === 'SUBMITTED');
  }

  get approvedClaimsCount(): number {
    return this.claims.filter((claim) => claim.status === 'APPROVED').length;
  }

  get rejectedClaimsCount(): number {
    return this.claims.filter((claim) => claim.status === 'REJECTED').length;
  }

  viewClaimDetails(claim: ManagerClaim): void {
    this.selectedClaim = claim;
  }

  closeClaimDetails(): void {
    this.selectedClaim = null;
  }

  private withDecision(claim: ExpenseClaim) {
    return this.workflowApi.getCurrentApproval(claim.claimId).pipe(
      map((approval) => ({
        ...claim,
        employeeName: `Employee #${claim.employeeId}`,
        status: approval.decision,
      })),
      catchError((error: unknown) =>
        error instanceof HttpErrorResponse && error.status === 404
          ? of({ ...claim, employeeName: `Employee #${claim.employeeId}` })
          : throwError(() => error),
      ),
    );
  }
}
