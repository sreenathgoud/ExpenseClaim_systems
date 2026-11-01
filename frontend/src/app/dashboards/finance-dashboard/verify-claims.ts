import { CommonModule } from '@angular/common';
import { Component } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';

type FinanceStatus = 'PENDING' | 'VERIFIED' | 'REJECTED';
type PaymentStatus = 'PENDING' | 'PROCESSING' | 'COMPLETED' | 'FAILED';

interface ReimbursementRecord {
  reimbursementId: number;
  claimId: number;
  verifiedBy: number | null;
  financeStatus: FinanceStatus;
  rejectionReason: string;
  approvedAmount: number;
  paymentStatus: PaymentStatus;
  createdAt: string;
  paidAt: string | null;
  claimAmount: number;
}

@Component({
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  selector: 'app-verify-claims',
  styleUrl: './verify-claims.css',
  templateUrl: './verify-claims.html',
})
export class VerifyClaims {
  readonly sampleData = true;
  searchText = '';
  financeStatusFilter: FinanceStatus | '' = '';
  paymentStatusFilter: PaymentStatus | '' = '';
  selectedReimbursement: ReimbursementRecord | null = null;
  approvedAmountInput: number | null = null;
  rejectionReasonInput = '';
  validationMessage = '';
  actionMessage = '';

  readonly reimbursements: ReimbursementRecord[] = [
    {
      reimbursementId: 7001,
      claimId: 2003,
      verifiedBy: 4001,
      financeStatus: 'VERIFIED',
      rejectionReason: '',
      approvedAmount: 6400,
      paymentStatus: 'COMPLETED',
      createdAt: '2026-10-22T11:30:00',
      paidAt: '2026-10-25T09:00:00',
      claimAmount: 6400,
    },
    {
      reimbursementId: 7002,
      claimId: 2004,
      verifiedBy: 4001,
      financeStatus: 'REJECTED',
      rejectionReason: 'Receipt could not be verified.',
      approvedAmount: 0,
      paymentStatus: 'FAILED',
      createdAt: '2026-10-18T10:00:00',
      paidAt: null,
      claimAmount: 1250,
    },
    {
      reimbursementId: 7003,
      claimId: 2005,
      verifiedBy: null,
      financeStatus: 'PENDING',
      rejectionReason: '',
      approvedAmount: 1450,
      paymentStatus: 'PENDING',
      createdAt: '2026-10-29T13:15:00',
      paidAt: null,
      claimAmount: 1450,
    },
    {
      reimbursementId: 7004,
      claimId: 1998,
      verifiedBy: 4001,
      financeStatus: 'VERIFIED',
      rejectionReason: '',
      approvedAmount: 5200,
      paymentStatus: 'PROCESSING',
      createdAt: '2026-10-10T15:45:00',
      paidAt: null,
      claimAmount: 5500,
    },
    {
      reimbursementId: 7005,
      claimId: 2006,
      verifiedBy: null,
      financeStatus: 'PENDING',
      rejectionReason: '',
      approvedAmount: 3100,
      paymentStatus: 'PENDING',
      createdAt: '2026-10-30T12:00:00',
      paidAt: null,
      claimAmount: 3100,
    },
  ];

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
    if (record.financeStatus !== 'PENDING') {
      return;
    }

    this.selectedReimbursement = record;
    this.approvedAmountInput = record.approvedAmount;
    this.rejectionReasonInput = '';
    this.validationMessage = '';
    this.actionMessage = '';
  }

  closeVerification(): void {
    this.selectedReimbursement = null;
    this.validationMessage = '';
  }

  verifyClaim(): void {
    const record = this.selectedReimbursement;
    const amount = this.approvedAmountInput;
    if (!record || record.financeStatus !== 'PENDING') {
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

    record.approvedAmount = amount;
    record.financeStatus = 'VERIFIED';
    record.verifiedBy = 4001;
    this.actionMessage = `Reimbursement #${record.reimbursementId} was verified in the sample preview.`;
    this.closeVerification();
  }

  rejectClaim(): void {
    const record = this.selectedReimbursement;
    const reason = this.rejectionReasonInput.trim();
    this.validationMessage = '';
    if (!record || record.financeStatus !== 'PENDING') {
      return;
    }
    if (!reason) {
      this.validationMessage = 'A rejection reason is required.';
      return;
    }
    if (!window.confirm(`Reject reimbursement #${record.reimbursementId}?`)) {
      return;
    }

    record.financeStatus = 'REJECTED';
    record.rejectionReason = reason;
    record.verifiedBy = 4001;
    this.actionMessage = `Reimbursement #${record.reimbursementId} was rejected in the sample preview.`;
    this.closeVerification();
  }
}
