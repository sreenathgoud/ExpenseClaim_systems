import { CommonModule } from '@angular/common';
import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

type FinanceStatus = 'PENDING' | 'VERIFIED' | 'REJECTED';
type PaymentStatus = 'PENDING' | 'COMPLETED';

interface Reimbursement {
  reimbursementId: number;
  claimId: number;
  verifiedBy: number | null;
  financeStatus: FinanceStatus;
  rejectionReason: string;
  approvedAmount: number;
  paymentStatus: PaymentStatus;
  createdAt: string;
  paidAt: string | null;
}

@Component({
  standalone: true,
  imports: [CommonModule, RouterLink],
  selector: 'app-finance-dashboard',
  styleUrl: './finance-dashboard.css',
  templateUrl: './finance-dashboard.html',
})
export class FinanceDashboard {
  readonly sampleData = true;

  readonly reimbursements: Reimbursement[] = [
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
    },
    {
      reimbursementId: 7002,
      claimId: 2004,
      verifiedBy: 4001,
      financeStatus: 'REJECTED',
      rejectionReason: 'Receipt could not be verified.',
      approvedAmount: 0,
      paymentStatus: 'PENDING',
      createdAt: '2026-10-18T10:00:00',
      paidAt: null,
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
    },
    {
      reimbursementId: 7004,
      claimId: 1998,
      verifiedBy: 4001,
      financeStatus: 'VERIFIED',
      rejectionReason: '',
      approvedAmount: 5200,
      paymentStatus: 'COMPLETED',
      createdAt: '2026-10-10T15:45:00',
      paidAt: '2026-10-13T09:30:00',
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
    },
  ];

  get pendingVerification(): Reimbursement[] {
    return this.reimbursements.filter((item) => item.financeStatus === 'PENDING');
  }

  get verifiedCount(): number {
    return this.reimbursements.filter((item) => item.financeStatus === 'VERIFIED').length;
  }

  get rejectedCount(): number {
    return this.reimbursements.filter((item) => item.financeStatus === 'REJECTED').length;
  }

  get completedPaymentsCount(): number {
    return this.reimbursements.filter((item) => item.paymentStatus === 'COMPLETED').length;
  }
}
