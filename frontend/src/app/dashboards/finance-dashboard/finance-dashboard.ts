import { CommonModule } from '@angular/common';
import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { forkJoin, map, of, switchMap } from 'rxjs';
import { AuthenticationService } from '../../auth/authentication.service';
import { ExpenseClaim, Reimbursement, WorkflowApiService } from '../../services/workflow-api.service';

interface FinanceReimbursement extends Reimbursement {
  claimAmount: number;
}

@Component({
  standalone: true,
  imports: [CommonModule, RouterLink],
  selector: 'app-finance-dashboard',
  styleUrl: './finance-dashboard.css',
  templateUrl: './finance-dashboard.html',
})
export class FinanceDashboard implements OnInit {
  readonly authentication = inject(AuthenticationService);
  private readonly workflowApi = inject(WorkflowApiService);
  private readonly changeDetector = inject(ChangeDetectorRef);

  reimbursements: FinanceReimbursement[] = [];
  isLoading = true;
  loadError = '';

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
          this.changeDetector.markForCheck();
        },
        error: (error: unknown) => {
          this.loadError = this.workflowApi.getErrorMessage(error);
          this.isLoading = false;
          this.changeDetector.markForCheck();
        },
      });
  }

  get pendingVerification(): FinanceReimbursement[] {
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

  private withClaimAmount(item: Reimbursement) {
    return this.workflowApi.getFinanceClaim(item.claimId).pipe(
      map((claim: ExpenseClaim) => ({ ...item, claimAmount: claim.claimAmount })),
    );
  }
}
