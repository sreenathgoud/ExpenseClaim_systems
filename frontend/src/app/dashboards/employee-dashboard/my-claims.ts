import { CommonModule } from '@angular/common';
import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { catchError, forkJoin, map, of, switchMap, throwError } from 'rxjs';
import { EmployeeApiService } from '../../services/employee-api.service';
import {
  ClaimApproval,
  ClaimReceipt,
  ExpenseClaim,
  ExpenseClaimStatus,
  Reimbursement,
  WorkflowApiService,
} from '../../services/workflow-api.service';

interface EmployeeClaim extends ExpenseClaim {
  receipts: ClaimReceipt[];
  approval: ClaimApproval | null;
  reimbursement: Reimbursement | null;
}

@Component({
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  selector: 'app-my-claims',
  styleUrl: './my-claims.css',
  templateUrl: './my-claims.html',
})
export class MyClaims implements OnInit {
  private readonly employeeApi = inject(EmployeeApiService);
  private readonly workflowApi = inject(WorkflowApiService);
  private readonly changeDetector = inject(ChangeDetectorRef);

  searchClaimId = '';
  statusFilter: ExpenseClaimStatus | '' = '';
  dateFilter = '';
  selectedClaim: EmployeeClaim | null = null;
  claims: EmployeeClaim[] = [];
  employeeId: number | null = null;
  isLoading = true;
  loadError = '';

  ngOnInit(): void {
    this.employeeApi
      .getCurrentEmployee()
      .pipe(
        switchMap((employee) => {
          this.employeeId = employee.employeeId;
          return this.workflowApi.getEmployeeClaims(employee.employeeId).pipe(
            switchMap((claims) =>
              claims.length === 0
                ? of([])
                : forkJoin(
                    claims.map((claim) =>
                      forkJoin({
                        receipts: this.workflowApi.getClaimReceipts(
                          claim.claimId,
                          employee.employeeId,
                        ),
                        approval: this.workflowApi.getCurrentApproval(claim.claimId).pipe(
                          catchError((error: unknown) =>
                            error instanceof HttpErrorResponse && error.status === 404
                              ? of(null)
                              : throwError(() => error),
                          ),
                        ),
                        reimbursement: this.workflowApi.getReimbursementByClaimId(
                          claim.claimId,
                        ).pipe(
                          catchError((error: unknown) =>
                            error instanceof HttpErrorResponse && error.status === 404
                              ? of(null)
                              : throwError(() => error),
                          ),
                        ),
                      }).pipe(
                        map(({ receipts, approval, reimbursement }) => ({
                          ...claim,
                          status: approval?.decision ?? claim.status,
                          receipts,
                          approval,
                          reimbursement,
                        })),
                      ),
                    ),
                  ),
            ),
          );
        }),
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

  get filteredClaims(): EmployeeClaim[] {
    const query = this.searchClaimId.trim().toLowerCase();
    return this.claims.filter((claim) => {
      const matchesId = !query || String(claim.claimId).includes(query);
      const matchesStatus = !this.statusFilter || claim.status === this.statusFilter;
      const matchesDate = !this.dateFilter || claim.claimDate === this.dateFilter;
      return matchesId && matchesStatus && matchesDate;
    });
  }

  get totalClaims(): number {
    return this.claims.length;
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

  viewDetails(claim: EmployeeClaim): void {
    this.selectedClaim = claim;
  }

  closeDetails(): void {
    this.selectedClaim = null;
  }

  downloadReceipt(claim: EmployeeClaim, receipt: ClaimReceipt): void {
    const employeeId = this.employeeId;
    if (employeeId === null) return;
    this.workflowApi
      .downloadClaimReceipt(claim.claimId, employeeId, receipt.receiptId)
      .subscribe({
        next: (file) => {
          const url = URL.createObjectURL(file);
          const link = document.createElement('a');
          link.href = url;
          link.download = receipt.fileName;
          link.click();
          URL.revokeObjectURL(url);
        },
        error: (error: unknown) => {
          this.loadError = this.workflowApi.getErrorMessage(error);
          this.changeDetector.markForCheck();
        },
      });
  }
}
