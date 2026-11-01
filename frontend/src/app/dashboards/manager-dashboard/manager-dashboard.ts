import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';

type ClaimStatus = 'PENDING' | 'APPROVED' | 'REJECTED';

interface ManagerClaim {
  claimId: number;
  employeeId: number;
  employeeName: string;
  claimDescription: string;
  claimDate: string;
  claimAmount: number;
  submittedAt: string;
  status: ClaimStatus;
}

@Component({
  standalone: true,
  imports: [CommonModule, RouterLink],
  selector: 'app-manager-dashboard',
  styleUrl: './manager-dashboard.css',
  templateUrl: './manager-dashboard.html',
})
export class ManagerDashboard {
  readonly sampleData = true;
  selectedClaim: ManagerClaim | null = null;

  readonly claims: ManagerClaim[] = [
    {
      claimId: 2001,
      employeeId: 1001,
      employeeName: 'Aarav Sharma',
      claimDescription: 'Client visit travel and meals',
      claimDate: '2026-10-28',
      claimAmount: 3350,
      submittedAt: '2026-10-29T09:30:00',
      status: 'PENDING',
    },
    {
      claimId: 2002,
      employeeId: 1004,
      employeeName: 'Mei Chen',
      claimDescription: 'Software conference travel',
      claimDate: '2026-10-24',
      claimAmount: 8200,
      submittedAt: '2026-10-25T14:15:00',
      status: 'PENDING',
    },
    {
      claimId: 2003,
      employeeId: 1002,
      employeeName: 'Priya Patel',
      claimDescription: 'Project accommodation',
      claimDate: '2026-10-20',
      claimAmount: 6400,
      submittedAt: '2026-10-21T11:15:00',
      status: 'APPROVED',
    },
    {
      claimId: 2004,
      employeeId: 1001,
      employeeName: 'Aarav Sharma',
      claimDescription: 'Office supplies purchase',
      claimDate: '2026-10-12',
      claimAmount: 1250,
      submittedAt: '2026-10-13T10:00:00',
      status: 'REJECTED',
    },
  ];

  get pendingClaims(): ManagerClaim[] {
    return this.claims.filter((claim) => claim.status === 'PENDING');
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
}
