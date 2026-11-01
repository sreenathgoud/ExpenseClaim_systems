import { CommonModule } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { forkJoin, map, of, switchMap } from 'rxjs';
import { AuthenticationService } from '../../auth/authentication.service';
import { ExpenseClaim, Reimbursement, WorkflowApiService } from '../../services/workflow-api.service';

interface ReimbursementRecord extends Reimbursement {
  claimAmount: number;
}

@Component({
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  selector: 'app-verify-claims',
  styleUrl: './verify-claims.css',
  templateUrl: './verify-claims.html',
})
export class VerifyClaims implements OnInit {
  private readonly authentication = inject(AuthenticationService);
  private readonly workflowApi = inject(WorkflowApiService);

  searchText = '';
  financeStatusFilter: Reimbursement['financeStatus'] | '' = '';
  paymentStatusFilter: Reimbursement['paymentStatus'] | '' = '';
  selectedReimbursement: ReimbursementRecord | null = null;
  approvedAmountInput: number | null = null;
  rejectionReasonInput = '';
  validationMessage = '';
  actionMessage = '';
  loadError = '';
  isLoading = true;
  isSubmitting = false;
  reimbursements: ReimbursementRecord[] = [];

  ngOnInit(): void {
    this.workflowApi
      .getReimbursements()
      .pipe(
        switchMap((reimbursements) =>
          reimbursements.length === 0
            ? of([])
            : forkJoin(reimbursements.map((item) => this.withClaimAmount(item))),
        ),
      )
      .subscribe({
        next: (reimbursements) => {
          this.reimbursements = reimbursements;
          this.isLoading = false;
        },
        error: (error: unknown) => {
          this.loadError = this.workflowApi.getErrorMessage(error);
          this.isLoading = false;
        },
      });
  }

  get filteredReimbursements(): ReimbursementRecord[] {
    const query = this.searchText.trim().toLowerCase();
    return this.reimbursements.filter((record) => {
      const matchesSearch =
        !query ||
        String(record.reimbursementId).includes(query) ||
        String(record.claimId).includes(query);
      const matchesFinanceStatus =
        !this.financeStatusFilter || record.financeStatus === this.financeStatusFilter;
      const matchesPaymentStatus =
        !this.paymentStatusFilter || record.paymentStatus === this.paymentStatusFilter;
      return matchesSearch && matchesFinanceStatus && matchesPaymentStatus;
    });
  }

  get pendingCount(): number {
    return this.reimbursements.filter((record) => record.financeStatus === 'PENDING').length;
  }

  get verifiedCount(): number {
    return this.reimbursements.filter((record) => record.financeStatus === 'VERIFIED').length;
  }

  get rejectedCount(): number {
    return this.reimbursements.filter((record) => record.financeStatus === 'REJECTED').length;
  }

  clearFilters(): void {
    this.searchText = '';
    this.financeStatusFilter = '';
    this.paymentStatusFilter = '';
  }

  openVerification(record: ReimbursementRecord): void {
    if (record.financeStatus !== 'PENDING') return;
    this.selectedReimbursement = record;
    this.approvedAmountInput = record.claimAmount;
    this.rejectionReasonInput = '';
    this.validationMessage = '';
    this.actionMessage = '';
  }

  closeVerification(): void {
    if (this.isSubmitting) return;
    this.selectedReimbursement = null;
    this.validationMessage = '';
  }

  verifyClaim(): void {
    const record = this.selectedReimbursement;
    const amount = this.approvedAmountInput;
    const verifiedBy = this.authentication.getUserId();
    if (!record || record.financeStatus !== 'PENDING' || this.isSubmitting) return;
    if (verifiedBy === null) {
      this.validationMessage = 'Your session is missing a user ID. Sign in again.';
      return;
    }
    if (amount === null || !Number.isFinite(amount) || amount <= 0) {
      this.validationMessage = 'Enter an approved amount greater than zero.';
      return;
    }
    if (amount > record.claimAmount) {
      this.validationMessage = 'Approved amount cannot exceed the original claim amount.';
      return;
    }
    if (!window.confirm(`Verify reimbursement #${record.reimbursementId} for ${amount.toFixed(2)}?`)) {
      return;
    }

    this.isSubmitting = true;
    this.workflowApi.verifyReimbursement(record.reimbursementId, verifiedBy, amount).subscribe({
      next: (updatedRecord) => {
        Object.assign(record, updatedRecord);
        this.actionMessage = `Reimbursement #${record.reimbursementId} was verified.`;
        this.isSubmitting = false;
        this.selectedReimbursement = null;
      },
      error: (error: unknown) => {
        this.validationMessage = this.workflowApi.getErrorMessage(error);
        this.isSubmitting = false;
      },
    });
  }

  rejectClaim(): void {
    const record = this.selectedReimbursement;
    const verifiedBy = this.authentication.getUserId();
    const reason = this.rejectionReasonInput.trim();
    this.validationMessage = '';
    if (!record || record.financeStatus !== 'PENDING' || this.isSubmitting) return;
    if (verifiedBy === null) {
      this.validationMessage = 'Your session is missing a user ID. Sign in again.';
      return;
    }
    if (!reason) {
      this.validationMessage = 'A rejection reason is required.';
      return;
    }
    if (!window.confirm(`Reject reimbursement #${record.reimbursementId}?`)) return;

    this.isSubmitting = true;
    this.workflowApi.rejectReimbursement(record.reimbursementId, verifiedBy, reason).subscribe({
      next: (updatedRecord) => {
        Object.assign(record, updatedRecord);
        this.actionMessage = `Reimbursement #${record.reimbursementId} was rejected.`;
        this.isSubmitting = false;
        this.selectedReimbursement = null;
      },
      error: (error: unknown) => {
        this.validationMessage = this.workflowApi.getErrorMessage(error);
        this.isSubmitting = false;
      },
    });
  }

  private withClaimAmount(item: Reimbursement) {
    return this.workflowApi.getManagerClaim(item.claimId).pipe(
      map((claim: ExpenseClaim) => ({ ...item, claimAmount: claim.claimAmount })),
    );
  }
}
