import { CommonModule } from '@angular/common';
import { Component } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';

type ClaimStatus = 'PENDING' | 'APPROVED' | 'REJECTED';
type ApprovalDecision = 'APPROVED' | 'REJECTED';

interface ClaimItem {
  itemId: number;
  claimId: number;
  categoryId: number;
  categoryName: string;
  description: string;
  amount: number;
  expenseDate: string;
}

interface ClaimReceipt {
  receiptId: number;
  claimId: number;
  fileName: string;
  uploadedAt: string;
}

interface ClaimApproval {
  approvalId: number;
  claimId: number;
  managerId: number;
  decision: ApprovalDecision;
  comments: string;
  decidedAt: string;
}

interface ApprovalHistoryEntry {
  historyId: number;
  claimId: number;
  managerId: number;
  decision: ApprovalDecision;
  comments: string;
  actionAt: string;
}

interface ClaimRecord {
  claimId: number;
  employeeId: number;
  employeeName: string;
  claimDescription: string;
  claimDate: string;
  claimAmount: number;
  status: ClaimStatus;
  submittedAt: string;
  items: ClaimItem[];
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
export class ClaimDetails {
  readonly sampleData = true;
  readonly claim: ClaimRecord | null;
  rejectionReason = '';
  rejectionError = '';
  actionMessage = '';
  selectedReceipt: ClaimReceipt | null = null;

  constructor(route: ActivatedRoute) {
    const claimId = Number(route.snapshot.paramMap.get('claimId'));
    this.claim = this.sampleClaims().find((claim) => claim.claimId === claimId) ?? null;
  }

  approveClaim(): void {
    if (!this.claim || this.claim.status !== 'PENDING') {
      return;
    }

    if (!window.confirm(`Approve claim #${this.claim.claimId}?`)) {
      return;
    }

    this.recordDecision('APPROVED', '');
    this.actionMessage = `Claim #${this.claim.claimId} was approved in the sample preview.`;
  }

  rejectClaim(): void {
    this.rejectionError = '';
    const reason = this.rejectionReason.trim();

    if (!this.claim || this.claim.status !== 'PENDING') {
      return;
    }
    if (!reason) {
      this.rejectionError = 'A rejection reason is required.';
      return;
    }
    if (!window.confirm(`Reject claim #${this.claim.claimId} with this reason?`)) {
      return;
    }

    this.recordDecision('REJECTED', reason);
    this.actionMessage = `Claim #${this.claim.claimId} was rejected in the sample preview.`;
  }

  viewReceipt(receipt: ClaimReceipt): void {
    this.selectedReceipt = receipt;
  }

  closeReceiptPreview(): void {
    this.selectedReceipt = null;
  }

  private recordDecision(decision: ApprovalDecision, comments: string): void {
    if (!this.claim) {
      return;
    }

    const decidedAt = new Date().toISOString();
    const approvalId = this.claim.claimId * 10 + this.claim.history.length + 1;
    const historyId = approvalId;
    this.claim.status = decision;
    this.claim.approval = {
      approvalId,
      claimId: this.claim.claimId,
      managerId: 3001,
      decision,
      comments,
      decidedAt,
    };
    this.claim.history.push({
      historyId,
      claimId: this.claim.claimId,
      managerId: 3001,
      decision,
      comments,
      actionAt: decidedAt,
    });
  }

  private sampleClaims(): ClaimRecord[] {
    return [
      {
        claimId: 2001,
        employeeId: 1001,
        employeeName: 'Aarav Sharma',
        claimDescription: 'Client visit travel and meals',
        claimDate: this.dateOffset(-3),
        claimAmount: 3350,
        status: 'PENDING',
        submittedAt: this.timestampOffset(0),
        items: [
          {
            itemId: 1,
            claimId: 2001,
            categoryId: 1,
            categoryName: 'Travel',
            description: 'Taxi to client office',
            amount: 2500,
            expenseDate: this.dateOffset(-3),
          },
          {
            itemId: 2,
            claimId: 2001,
            categoryId: 2,
            categoryName: 'Food',
            description: 'Lunch during client visit',
            amount: 850,
            expenseDate: this.dateOffset(-3),
          },
        ],
        receipts: [
          { receiptId: 1, claimId: 2001, fileName: 'Sample taxi receipt.pdf', uploadedAt: this.timestampOffset(0) },
          { receiptId: 2, claimId: 2001, fileName: 'Sample lunch receipt.jpg', uploadedAt: this.timestampOffset(0) },
        ],
        approval: null,
        history: [],
      },
      {
        claimId: 2002,
        employeeId: 1004,
        employeeName: 'Mei Chen',
        claimDescription: 'Software conference travel',
        claimDate: this.dateOffset(-7),
        claimAmount: 8200,
        status: 'PENDING',
        submittedAt: this.timestampOffset(-1),
        items: [
          {
            itemId: 3,
            claimId: 2002,
            categoryId: 1,
            categoryName: 'Travel',
            description: 'Conference transport',
            amount: 8200,
            expenseDate: this.dateOffset(-7),
          },
        ],
        receipts: [
          { receiptId: 3, claimId: 2002, fileName: 'Sample conference receipt.png', uploadedAt: this.timestampOffset(-1) },
        ],
        approval: null,
        history: [],
      },
      {
        claimId: 2005,
        employeeId: 1002,
        employeeName: 'Priya Patel',
        claimDescription: 'Local transport for project meeting',
        claimDate: this.dateOffset(-1),
        claimAmount: 1450,
        status: 'PENDING',
        submittedAt: this.timestampOffset(-2),
        items: [
          {
            itemId: 4,
            claimId: 2005,
            categoryId: 1,
            categoryName: 'Travel',
            description: 'Local transport to project meeting',
            amount: 1450,
            expenseDate: this.dateOffset(-1),
          },
        ],
        receipts: [],
        approval: null,
        history: [],
      },
    ];
  }

  private timestampOffset(dayOffset: number): string {
    return `${this.dateOffset(dayOffset)}T10:00:00`;
  }

  private dateOffset(dayOffset: number): string {
    const date = new Date();
    date.setDate(date.getDate() + dayOffset);
    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, '0');
    const day = String(date.getDate()).padStart(2, '0');
    return `${year}-${month}-${day}`;
  }
}
