import { CommonModule } from '@angular/common';
import { Component } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';

type ApprovalDecision = 'APPROVED' | 'REJECTED';

interface ApprovalRecord {
  historyId: number;
  claimId: number;
  employeeName: string;
  managerId: number;
  decision: ApprovalDecision;
  comments: string;
  actionAt: string;
  claimDescription: string;
  claimAmount: number;
}

@Component({
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  selector: 'app-approval-history',
  styleUrl: './approval-history.css',
  templateUrl: './approval-history.html',
})
export class ApprovalHistory {
  readonly sampleData = true;
  searchText = '';
  decisionFilter: ApprovalDecision | '' = '';
  decisionDateFilter = '';
  selectedRecord: ApprovalRecord | null = null;

  readonly records: ApprovalRecord[] = [
    {
      historyId: 9001,
      claimId: 2003,
      employeeName: 'Priya Patel',
      managerId: 3001,
      decision: 'APPROVED',
      comments: 'Business travel expenses verified.',
      actionAt: '2026-10-22T11:15:00',
      claimDescription: 'Project accommodation',
      claimAmount: 6400,
    },
    {
      historyId: 9002,
      claimId: 2004,
      employeeName: 'Aarav Sharma',
      managerId: 3001,
      decision: 'REJECTED',
      comments: 'Receipt was missing for the purchase.',
      actionAt: '2026-10-14T10:00:00',
      claimDescription: 'Office supplies purchase',
      claimAmount: 1250,
    },
    {
      historyId: 9003,
      claimId: 1998,
      employeeName: 'Mei Chen',
      managerId: 3001,
      decision: 'APPROVED',
      comments: 'Within the approved travel policy.',
      actionAt: '2026-10-09T15:30:00',
      claimDescription: 'Regional project travel',
      claimAmount: 5200,
    },
  ];

  get filteredRecords(): ApprovalRecord[] {
    const query = this.searchText.trim().toLowerCase();
    return this.records.filter((record) => {
      const matchesSearch =
        !query ||
        String(record.claimId).includes(query) ||
        record.employeeName.toLowerCase().includes(query);
      const matchesDecision = !this.decisionFilter || record.decision === this.decisionFilter;
      const matchesDate =
        !this.decisionDateFilter || record.actionAt.slice(0, 10) === this.decisionDateFilter;
      return matchesSearch && matchesDecision && matchesDate;
    });
  }

  get approvedCount(): number {
    return this.records.filter((record) => record.decision === 'APPROVED').length;
  }

  get rejectedCount(): number {
    return this.records.filter((record) => record.decision === 'REJECTED').length;
  }

  clearFilters(): void {
    this.searchText = '';
    this.decisionFilter = '';
    this.decisionDateFilter = '';
  }

  viewDetails(record: ApprovalRecord): void {
    this.selectedRecord = record;
  }

  closeDetails(): void {
    this.selectedRecord = null;
  }
}
