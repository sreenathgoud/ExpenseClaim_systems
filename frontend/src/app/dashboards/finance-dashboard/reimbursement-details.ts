import { CommonModule } from '@angular/common';
import { Component } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';

type FinanceStatus = 'PENDING' | 'VERIFIED' | 'REJECTED';
type PaymentStatus = 'PENDING' | 'PROCESSING' | 'COMPLETED' | 'FAILED';
type PaymentMode = 'BANK_TRANSFER' | 'CASH' | 'UPI' | 'CHEQUE';
type TransactionStatus = 'PENDING' | 'COMPLETED' | 'FAILED';

interface PaymentTransaction {
  transactionId: number;
  reimbursementId: number;
  paymentMode: PaymentMode;
  transactionRef: string;
  amount: number;
  status: TransactionStatus;
  transactionDate: string;
}

interface ReimbursementDetailsRecord {
  reimbursementId: number;
  claimId: number;
  verifiedBy: number | null;
  financeStatus: FinanceStatus;
  rejectionReason: string;
  approvedAmount: number;
  paymentStatus: PaymentStatus;
  createdAt: string;
  paidAt: string | null;
  transaction: PaymentTransaction | null;
}

@Component({
  standalone: true,
  imports: [CommonModule, RouterLink],
  selector: 'app-reimbursement-details',
  styleUrl: './reimbursement-details.css',
  templateUrl: './reimbursement-details.html',
})
export class ReimbursementDetails {
  readonly sampleData = true;
  readonly reimbursement: ReimbursementDetailsRecord | null;

  constructor(route: ActivatedRoute) {
    const reimbursementId = Number(route.snapshot.paramMap.get('reimbursementId'));
    this.reimbursement =
      this.sampleReimbursements().find((record) => record.reimbursementId === reimbursementId) ?? null;
  }

  private sampleReimbursements(): ReimbursementDetailsRecord[] {
    return [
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
        transaction: {
          transactionId: 8101,
          reimbursementId: 7001,
          paymentMode: 'BANK_TRANSFER',
          transactionRef: 'SAMPLE-TRANSFER-7001',
          amount: 6400,
          status: 'COMPLETED',
          transactionDate: '2026-10-25T09:00:00',
        },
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
        transaction: {
          transactionId: 8102,
          reimbursementId: 7002,
          paymentMode: 'UPI',
          transactionRef: 'SAMPLE-UPI-7002',
          amount: 0,
          status: 'FAILED',
          transactionDate: '2026-10-19T10:30:00',
        },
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
        transaction: {
          transactionId: 8103,
          reimbursementId: 7003,
          paymentMode: 'BANK_TRANSFER',
          transactionRef: 'SAMPLE-TRANSFER-7003',
          amount: 1450,
          status: 'PENDING',
          transactionDate: '2026-10-30T10:00:00',
        },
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
        transaction: {
          transactionId: 8104,
          reimbursementId: 7004,
          paymentMode: 'CASH',
          transactionRef: 'SAMPLE-CHEQUE-7004',
          amount: 5200,
          status: 'PENDING',
          transactionDate: '2026-10-14T12:00:00',
        },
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
        transaction: null,
      },
    ];
  }
}
