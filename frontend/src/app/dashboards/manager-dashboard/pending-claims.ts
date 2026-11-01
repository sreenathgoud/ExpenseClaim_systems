import { CommonModule } from '@angular/common';
import { Component } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';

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
export class PendingClaims {
  readonly sampleData = true;
  searchText = '';
  claimDateFilter = '';
  minimumAmount: number | null = null;
  maximumAmount: number | null = null;

  readonly claims: PendingClaim[] = [
    {
      claimId: 2001,
      employeeId: 1001,
      employeeName: 'Aarav Sharma',
      claimDescription: 'Client visit travel and meals',
      claimDate: this.dateOffset(-3),
      claimAmount: 3350,
      submittedAt: this.localTimestamp(0),
      status: 'PENDING',
    },
    {
      claimId: 2002,
      employeeId: 1004,
      employeeName: 'Mei Chen',
      claimDescription: 'Software conference travel',
      claimDate: this.dateOffset(-7),
      claimAmount: 8200,
      submittedAt: this.localTimestamp(-1),
      status: 'PENDING',
    },
    {
      claimId: 2005,
      employeeId: 1002,
      employeeName: 'Priya Patel',
      claimDescription: 'Local transport for project meeting',
      claimDate: this.dateOffset(-1),
      claimAmount: 1450,
      submittedAt: this.localTimestamp(-2),
      status: 'PENDING',
    },
  ];

  get filteredClaims(): PendingClaim[] {
    const query = this.searchText.trim().toLowerCase();
    return this.claims.filter((claim) => {
      const matchesSearch =
        !query ||
        String(claim.claimId).includes(query) ||
        claim.employeeName.toLowerCase().includes(query) ||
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
    return this.claims.reduce(
      (total, claim) => total + Math.round(claim.claimAmount * 100),
      0,
    ) / 100;
  }

  get claimsSubmittedToday(): number {
    const today = this.localDate(0);
    return this.claims.filter((claim) => claim.submittedAt.slice(0, 10) === today).length;
  }

  clearFilters(): void {
    this.searchText = '';
    this.claimDateFilter = '';
    this.minimumAmount = null;
    this.maximumAmount = null;
  }

  private localTimestamp(dayOffset: number): string {
    return `${this.localDate(dayOffset)}T10:00:00`;
  }

  private dateOffset(dayOffset: number): string {
    return this.localDate(dayOffset);
  }

  private localDate(dayOffset: number): string {
    const date = new Date();
    date.setDate(date.getDate() + dayOffset);
    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, '0');
    const day = String(date.getDate()).padStart(2, '0');
    return `${year}-${month}-${day}`;
  }
}
