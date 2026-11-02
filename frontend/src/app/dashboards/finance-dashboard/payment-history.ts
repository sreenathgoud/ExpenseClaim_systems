import { CommonModule } from '@angular/common';
import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AuthenticationService } from '../../auth/authentication.service';
import { PaymentTransaction, WorkflowApiService } from '../../services/workflow-api.service';

@Component({
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  selector: 'app-payment-history',
  styleUrl: './verify-claims.css',
  templateUrl: './payment-history.html',
})
export class PaymentHistory implements OnInit {
  readonly authentication = inject(AuthenticationService);
  private readonly workflowApi = inject(WorkflowApiService);
  private readonly changeDetector = inject(ChangeDetectorRef);

  searchText = '';
  statusFilter: PaymentTransaction['status'] | '' = '';
  paymentModeFilter: PaymentTransaction['paymentMode'] | '' = '';
  transactions: PaymentTransaction[] = [];
  isLoading = true;
  loadError = '';

  ngOnInit(): void {
    this.workflowApi.getAllPaymentTransactions().subscribe({
      next: (transactions) => {
        this.transactions = [...transactions].sort((left, right) =>
          right.transactionDate.localeCompare(left.transactionDate),
        );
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

  get filteredTransactions(): PaymentTransaction[] {
    const query = this.searchText.trim().toLowerCase();
    return this.transactions.filter((transaction) => {
      const matchesSearch =
        !query ||
        String(transaction.transactionId).includes(query) ||
        String(transaction.reimbursementId).includes(query) ||
        (transaction.transactionRef ?? '').toLowerCase().includes(query);
      const matchesStatus = !this.statusFilter || transaction.status === this.statusFilter;
      const matchesMode = !this.paymentModeFilter || transaction.paymentMode === this.paymentModeFilter;
      return matchesSearch && matchesStatus && matchesMode;
    });
  }

  get completedCount(): number {
    return this.transactions.filter((transaction) => transaction.status === 'COMPLETED').length;
  }

  clearFilters(): void {
    this.searchText = '';
    this.statusFilter = '';
    this.paymentModeFilter = '';
  }
}
