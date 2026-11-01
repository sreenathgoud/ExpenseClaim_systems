import { CommonModule } from '@angular/common';
import { Component } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';

type ClaimStatus = 'PENDING' | 'APPROVED' | 'REJECTED';

interface ClaimItem {
  categoryName: string;
  description: string;
  amount: number;
  expenseDate: string;
}

interface ClaimApproval {
  decision: 'APPROVED' | 'REJECTED';
  comments: string;
  decidedAt: string;
}

interface EmployeeClaim {
  claimId: number;
  claimDescription: string;
  claimDate: string;
  claimAmount: number;
  status: ClaimStatus;
  submittedAt: string;
  items: ClaimItem[];
  receipts: string[];
  approval: ClaimApproval | null;
}

@Component({
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  selector: 'app-my-claims',
  styleUrl: './my-claims.css',
  templateUrl: './my-claims.html',
})
export class MyClaims {
  searchClaimId = '';
  statusFilter: ClaimStatus | '' = '';
  dateFilter = '';
  selectedClaim: EmployeeClaim | null = null;

  readonly claims: EmployeeClaim[] = [
    {
      claimId: 1001,
      claimDescription: 'Client visit travel and meals',
      claimDate: '2026-10-28',
      claimAmount: 3350,
      status: 'PENDING',
      submittedAt: '2026-10-29T09:30:00',
      items: [
        {
          categoryName: 'Travel',
          description: 'Taxi to client office',
          amount: 2500,
          expenseDate: '2026-10-28',
        },
        {
          categoryName: 'Food',
          description: 'Lunch during client visit',
          amount: 850,
          expenseDate: '2026-10-28',
        },
      ],
      receipts: ['taxi-receipt.pdf', 'lunch-receipt.jpg'],
      approval: null,
    },
    {
      claimId: 1002,
      claimDescription: 'Project accommodation',
      claimDate: '2026-10-20',
      claimAmount: 6400,
      status: 'APPROVED',
      submittedAt: '2026-10-21T11:15:00',
      items: [
        {
          categoryName: 'Accommodation',
          description: 'One night near project site',
          amount: 6400,
          expenseDate: '2026-10-20',
        },
      ],
      receipts: ['hotel-invoice.png'],
      approval: {
        decision: 'APPROVED',
        comments: 'Receipt verified. Approved.',
        decidedAt: '2026-10-23T14:10:00',
      },
    },
    {
      claimId: 1003,
      claimDescription: 'Office supplies purchase',
      claimDate: '2026-10-12',
      claimAmount: 1250,
      status: 'REJECTED',
      submittedAt: '2026-10-13T10:00:00',
      items: [
        {
          categoryName: 'Office Supplies',
          description: 'Printer paper and notebooks',
          amount: 1250,
          expenseDate: '2026-10-12',
        },
      ],
      receipts: [],
      approval: {
        decision: 'REJECTED',
        comments: 'Please provide an itemized receipt for this purchase.',
        decidedAt: '2026-10-15T16:45:00',
      },
    },
  ];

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
    return this.claims.filter((claim) => claim.status === 'PENDING').length;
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
}
