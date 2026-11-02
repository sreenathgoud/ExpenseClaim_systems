import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { catchError, forkJoin, map, of, switchMap, throwError } from 'rxjs';
import { AuthenticationService } from '../../auth/authentication.service';
import { ExpenseClaim, WorkflowApiService } from '../../services/workflow-api.service';

interface PendingClaim {
  claimId: number;
  employeeId: number;
  employeeName: string;
  claimDescription: string;
  claimDate: string;
  claimAmount: number;
  submittedAt: string;
  status: 'PENDING';
}

@Component({
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  selector: 'app-pending-claims',
  styleUrl: './pending-claims.css',
  templateUrl: './pending-claims.html',
})
export class PendingClaims implements OnInit {
  readonly authentication = inject(AuthenticationService);
  private readonly workflowApi = inject(WorkflowApiService);
  private readonly changeDetector = inject(ChangeDetectorRef);

  searchText = '';
  claimDateFilter = '';
  minimumAmount: number | null = null;
  maximumAmount: number | null = null;
  claims: PendingClaim[] = [];
  isLoading = true;
  loadError = '';

  ngOnInit(): void {
    this.workflowApi
      .getManagerClaims()
      .pipe(
        switchMap((claims) => {
          const submittedClaims = claims.filter((claim) => claim.status === 'SUBMITTED');
          return submittedClaims.length === 0
            ? of([])
            : forkJoin(submittedClaims.map((claim) => this.withoutDecision(claim)));
        }),
        map((claims) => claims.filter((claim): claim is PendingClaim => claim !== null)),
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

  get filteredClaims(): PendingClaim[] {
    const query = this.searchText.trim().toLowerCase();
    return this.claims.filter((claim) => {
      const matchesSearch =
        !query ||
        String(claim.claimId).includes(query) ||
        String(claim.employeeId).includes(query) ||
        claim.claimDescription.toLowerCase().includes(query);
      const matchesDate = !this.claimDateFilter || claim.claimDate === this.claimDateFilter;
      const matchesMinimum =
        this.minimumAmount === null || claim.claimAmount >= this.minimumAmount;
      const matchesMaximum =
        this.maximumAmount === null || claim.claimAmount <= this.maximumAmount;
      return matchesSearch && matchesDate && matchesMinimum && matchesMaximum;
    });
  }

  get totalAmountPending(): number {
    return (
      this.claims.reduce(
        (total, claim) => total + Math.round(claim.claimAmount * 100),
        0,
      ) / 100
    );
  }

  get claimsSubmittedToday(): number {
    const today = new Date().toISOString().slice(0, 10);
    return this.claims.filter((claim) => claim.submittedAt.slice(0, 10) === today).length;
  }

  clearFilters(): void {
    this.searchText = '';
    this.claimDateFilter = '';
    this.minimumAmount = null;
    this.maximumAmount = null;
  }

  private withoutDecision(claim: ExpenseClaim) {
    return this.workflowApi.getCurrentApproval(claim.claimId).pipe(
      map(() => null),
      catchError((error: unknown) =>
        error instanceof HttpErrorResponse && error.status === 404
          ? of({
              claimId: claim.claimId,
              employeeId: claim.employeeId,
              employeeName: `Employee #${claim.employeeId}`,
              claimDescription: claim.claimDescription,
              claimDate: claim.claimDate,
              claimAmount: claim.claimAmount,
              submittedAt: claim.submittedAt ?? claim.createdAt,
              status: 'PENDING' as const,
            })
          : throwError(() => error),
      ),
    );
  }
}
