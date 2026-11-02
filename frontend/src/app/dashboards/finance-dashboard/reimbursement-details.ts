import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { forkJoin, switchMap } from 'rxjs';
import { AuthenticationService } from '../../auth/authentication.service';
import {
  PaymentMode,
  PaymentTransaction,
  Reimbursement,
  TransactionStatus,
  WorkflowApiService,
} from '../../services/workflow-api.service';

@Component({
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  selector: 'app-reimbursement-details',
  styleUrl: './reimbursement-details.css',
  templateUrl: './reimbursement-details.html',
})
export class ReimbursementDetails implements OnInit {
  readonly authentication = inject(AuthenticationService);
  private readonly route = inject(ActivatedRoute);
  private readonly workflowApi = inject(WorkflowApiService);
  private readonly changeDetector = inject(ChangeDetectorRef);

  reimbursement: Reimbursement | null = null;
  transactions: PaymentTransaction[] = [];
  paymentMode: PaymentMode = 'BANK_TRANSFER';
  transactionRef = '';
  amount: number | null = null;
  transactionStatus: TransactionStatus = 'PENDING';
  actionMessage = '';
  loadError = '';
  isLoading = true;
  isSubmitting = false;

  ngOnInit(): void {
    const reimbursementId = Number(this.route.snapshot.paramMap.get('reimbursementId'));
    if (!Number.isSafeInteger(reimbursementId) || reimbursementId <= 0) {
      this.loadError = 'A valid reimbursement ID is required.';
      this.isLoading = false;
      return;
    }

    forkJoin({
      reimbursement: this.workflowApi.getReimbursement(reimbursementId),
      transactions: this.workflowApi.getPaymentTransactions(reimbursementId),
    }).subscribe({
      next: ({ reimbursement, transactions }) => {
        this.reimbursement = reimbursement;
        this.transactions = transactions;
        this.amount = reimbursement.approvedAmount;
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

  recordPayment(): void {
    const reimbursement = this.reimbursement;
    if (!reimbursement || this.isSubmitting) return;
    if (reimbursement.financeStatus !== 'VERIFIED') {
      this.actionMessage = 'Only verified reimbursements can have a payment record.';
      return;
    }
    if (this.amount === null || !Number.isFinite(this.amount) || this.amount <= 0) {
      this.actionMessage = 'Enter a payment amount greater than zero.';
      return;
    }
    if (reimbursement.approvedAmount === null || this.amount > reimbursement.approvedAmount) {
      this.actionMessage = 'Payment amount cannot exceed the approved amount.';
      return;
    }
    if (
      this.transactionStatus === 'COMPLETED' &&
      !window.confirm(
        `Confirm that ${this.amount.toFixed(2)} was manually provided. This only records the outcome and does not transfer funds.`,
      )
    ) {
      return;
    }

    this.isSubmitting = true;
    this.workflowApi
      .createPaymentTransaction(reimbursement.reimbursementId, {
        paymentMode: this.paymentMode,
        transactionRef: this.transactionRef.trim() || null,
        amount: this.amount,
        status: this.transactionStatus,
      })
      .pipe(
        switchMap(() =>
          forkJoin({
            reimbursement: this.workflowApi.getReimbursement(reimbursement.reimbursementId),
            transactions: this.workflowApi.getPaymentTransactions(reimbursement.reimbursementId),
          }),
        ),
      )
      .subscribe({
        next: ({ reimbursement: updatedReimbursement, transactions }) => {
          this.reimbursement = updatedReimbursement;
          this.transactions = transactions;
          this.actionMessage = this.transactionStatus === 'COMPLETED'
            ? 'Manual payment recorded as completed. No funds were transferred by this app.'
            : 'Manual payment record saved. No funds were transferred by this app.';
          this.isSubmitting = false;
          this.changeDetector.markForCheck();
        },
        error: (error: unknown) => {
          this.actionMessage = this.workflowApi.getErrorMessage(error);
          this.isSubmitting = false;
          this.changeDetector.markForCheck();
        },
      });
  }
}
