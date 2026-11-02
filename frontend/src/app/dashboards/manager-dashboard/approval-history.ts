import { CommonModule } from '@angular/common';
import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { forkJoin, map, of, switchMap } from 'rxjs';
import { AuthenticationService } from '../../auth/authentication.service';
import { ApprovalHistoryEntry, ExpenseClaim, WorkflowApiService } from '../../services/workflow-api.service';

interface ApprovalRecord extends ApprovalHistoryEntry {
  employeeName: string;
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
export class ApprovalHistory implements OnInit {
  readonly authentication = inject(AuthenticationService);
  private readonly workflowApi = inject(WorkflowApiService);
  private readonly changeDetector = inject(ChangeDetectorRef);

  searchText = '';
  decisionFilter: ApprovalHistoryEntry['decision'] | '' = '';
  decisionDateFilter = '';
  selectedRecord: ApprovalRecord | null = null;
  records: ApprovalRecord[] = [];
  isLoading = true;
  loadError = '';

  ngOnInit(): void {
    this.workflowApi
      .getManagerClaims()
      .pipe(
        switchMap((claims) => {
          const submittedClaims = claims.filter((claim) => claim.status !== 'DRAFT');
          return submittedClaims.length === 0
            ? of([])
            : forkJoin(submittedClaims.map((claim) => this.historyForClaim(claim)));
        }),
        map((records) => records.flat()),
      )
      .subscribe({
        next: (records) => {
          this.records = records;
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

  private historyForClaim(claim: ExpenseClaim) {
    return this.workflowApi.getApprovalHistory(claim.claimId).pipe(
      map((history) =>
        history.map((entry) => ({
          ...entry,
          employeeName: `Employee #${claim.employeeId}`,
          claimDescription: claim.claimDescription,
          claimAmount: claim.claimAmount,
        })),
      ),
    );
  }
}
