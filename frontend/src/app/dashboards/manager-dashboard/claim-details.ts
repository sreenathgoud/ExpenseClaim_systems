import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { catchError, forkJoin, map, of, switchMap, throwError } from 'rxjs';
import { AuthenticationService } from '../../auth/authentication.service';
import { WorkflowApiService, ClaimApproval, ClaimReceipt, ExpenseClaim, ApprovalHistoryEntry } from '../../services/workflow-api.service';

interface ClaimRecord extends ExpenseClaim {
  employeeName: string;
  receipts: ClaimReceipt[];
  approval: ClaimApproval | null;
  history: ApprovalHistoryEntry[];
}

@Component({
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  selector: 'app-claim-details',
  styleUrl: './claim-details.css',
  templateUrl: './claim-details.html',
})
export class ClaimDetails implements OnInit {
  readonly authentication = inject(AuthenticationService);
  private readonly route = inject(ActivatedRoute);
  private readonly workflowApi = inject(WorkflowApiService);
  private readonly changeDetector = inject(ChangeDetectorRef);

  claim: ClaimRecord | null = null;
  rejectionReason = '';
  rejectionError = '';
  actionMessage = '';
  loadError = '';
  reimbursementError = '';
  isLoading = true;
  isSubmitting = false;
  selectedReceipt: ClaimReceipt | null = null;

  ngOnInit(): void {
    const claimId = Number(this.route.snapshot.paramMap.get('claimId'));
    if (!Number.isSafeInteger(claimId) || claimId <= 0) {
      this.loadError = 'A valid claim ID is required.';
      this.isLoading = false;
      return;
    }

    this.workflowApi
      .getManagerClaim(claimId)
      .pipe(
        switchMap((claim) =>
          forkJoin({
            receipts: this.workflowApi.getClaimReceipts(claim.claimId, claim.employeeId),
            history: this.workflowApi.getApprovalHistory(claim.claimId),
            approval: this.workflowApi.getCurrentApproval(claim.claimId).pipe(
              catchError((error: unknown) =>
                error instanceof HttpErrorResponse && error.status === 404
                  ? of(null)
                  : throwError(() => error),
              ),
            ),
          }).pipe(
            map(({ receipts, history, approval }) => ({
              ...claim,
              employeeName: `Employee #${claim.employeeId}`,
              status: approval?.decision ?? claim.status,
              receipts,
              history,
              approval,
            })),
          ),
        ),
      )
      .subscribe({
        next: (claim) => {
          this.claim = claim;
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

  approveClaim(): void {
    if (!this.claim || this.claim.status !== 'SUBMITTED') return;
    if (!window.confirm(`Approve claim #${this.claim.claimId}?`)) return;
    this.recordDecision('APPROVED', '');
  }

  rejectClaim(): void {
    this.rejectionError = '';
    const reason = this.rejectionReason.trim();
    if (!this.claim || this.claim.status !== 'SUBMITTED') return;
    if (!reason) {
      this.rejectionError = 'A rejection reason is required.';
      return;
    }
    if (!window.confirm(`Reject claim #${this.claim.claimId} with this reason?`)) return;
    this.recordDecision('REJECTED', reason);
  }

  viewReceipt(receipt: ClaimReceipt): void {
    this.selectedReceipt = receipt;
  }

  downloadSelectedReceipt(): void {
    const claim = this.claim;
    const receipt = this.selectedReceipt;
    if (!claim || !receipt) return;

    this.workflowApi
      .downloadClaimReceipt(claim.claimId, claim.employeeId, receipt.receiptId)
      .subscribe({
        next: (file) => {
          const url = URL.createObjectURL(file);
          const link = document.createElement('a');
          link.href = url;
          link.download = receipt.fileName;
          link.click();
          setTimeout(() => URL.revokeObjectURL(url), 1000);
        },
        error: (error: unknown) => {
          this.loadError = this.workflowApi.getErrorMessage(error);
          this.changeDetector.markForCheck();
        },
      });
  }

  closeReceiptPreview(): void {
    this.selectedReceipt = null;
  }

  retryReimbursementCreation(): void {
    if (this.claim?.approval?.decision === 'APPROVED') this.ensureReimbursement();
  }

  private recordDecision(decision: ClaimApproval['decision'], comments: string): void {
    const claim = this.claim;
    if (!claim || this.isSubmitting) return;

    this.isSubmitting = true;
    this.workflowApi.recordClaimDecision(claim.claimId, decision, comments).subscribe({
      next: (approval) => {
        claim.approval = approval;
        claim.status = approval.decision;
        claim.history = [
          ...claim.history,
          {
            historyId: approval.approvalId,
            claimId: approval.claimId,
            managerId: approval.managerId,
            decision: approval.decision,
            comments: approval.comments,
            actionAt: approval.decidedAt,
          },
        ];
        this.actionMessage = `Claim #${claim.claimId} was ${decision.toLowerCase()}.`;
        this.isSubmitting = false;
        this.changeDetector.markForCheck();
        if (decision === 'APPROVED') this.ensureReimbursement();
      },
      error: (error: unknown) => {
        this.actionMessage = this.workflowApi.getErrorMessage(error);
        this.isSubmitting = false;
        this.changeDetector.markForCheck();
      },
    });
  }

  private ensureReimbursement(): void {
    const claim = this.claim;
    if (!claim) return;

    this.reimbursementError = '';
    this.workflowApi
      .getReimbursementByClaimId(claim.claimId)
      .pipe(
        catchError((error: unknown) =>
          error instanceof HttpErrorResponse && error.status === 404
            ? this.workflowApi.createReimbursement(claim.claimId, claim.employeeId)
            : throwError(() => error),
        ),
      )
      .subscribe({
        error: (error: unknown) => {
          this.reimbursementError = this.workflowApi.getErrorMessage(error);
          this.changeDetector.markForCheck();
        },
      });
  }
}
