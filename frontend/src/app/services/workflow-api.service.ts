import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import { API_GATEWAY_BASE_URL } from '../auth/authentication.service';

export type ExpenseClaimStatus =
  | 'DRAFT'
  | 'SUBMITTED'
  | 'UNDER_REVIEW'
  | 'APPROVED'
  | 'REJECTED'
  | 'FINANCE_VERIFICATION'
  | 'PAYMENT_PROCESSING'
  | 'REIMBURSED';

export interface ExpenseCategory {
  categoryId: number;
  categoryName: string;
  description: string;
  active: boolean;
}

export interface ExpenseItemRequest {
  categoryId: number;
  description: string;
  amount: number;
  expenseDate: string;
}

export interface ExpenseClaimRequest {
  claimDescription: string;
  claimDate: string;
  items: ExpenseItemRequest[];
}

export interface ExpenseClaimItem {
  itemId: number;
  categoryId: number;
  categoryName: string;
  description: string;
  amount: number;
  expenseDate: string;
}

export interface ExpenseClaim {
  claimId: number;
  employeeId: number;
  claimDescription: string;
  claimDate: string;
  claimAmount: number;
  status: ExpenseClaimStatus;
  submittedAt: string | null;
  createdAt: string;
  items: ExpenseClaimItem[];
}

export interface ClaimReceipt {
  receiptId: number;
  claimId: number;
  filePath: string;
  fileName: string;
}

export interface ClaimApproval {
  approvalId: number;
  claimId: number;
  managerId: number;
  decision: 'APPROVED' | 'REJECTED';
  comments: string;
  decidedAt: string;
}

export interface ApprovalHistoryEntry {
  historyId: number;
  claimId: number;
  managerId: number;
  decision: 'APPROVED' | 'REJECTED';
  comments: string;
  actionAt: string;
}

export interface Reimbursement {
  reimbursementId: number;
  claimId: number;
  verifiedBy: number | null;
  financeStatus: 'PENDING' | 'VERIFIED' | 'REJECTED';
  rejectionReason: string;
  approvedAmount: number | null;
  paymentStatus: 'PENDING' | 'PROCESSING' | 'COMPLETED' | 'FAILED';
  createdAt: string;
  paidAt: string | null;
}

export type PaymentMode = 'BANK_TRANSFER' | 'CASH' | 'UPI' | 'CHEQUE';
export type TransactionStatus = 'PENDING' | 'COMPLETED' | 'FAILED';

export interface PaymentTransaction {
  transactionId: number;
  reimbursementId: number;
  reimbursement?: { reimbursementId: number };
  paymentMode: PaymentMode;
  transactionRef: string | null;
  amount: number;
  status: TransactionStatus;
  transactionDate: string;
}

@Injectable({ providedIn: 'root' })
export class WorkflowApiService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${API_GATEWAY_BASE_URL}/api`;

  getExpenseCategories(): Observable<ExpenseCategory[]> {
    return this.http.get<ExpenseCategory[]>(`${this.apiUrl}/expense-categories/active`);
  }

  createExpenseClaim(request: ExpenseClaimRequest, employeeId: number): Observable<ExpenseClaim> {
    return this.http.post<ExpenseClaim>(`${this.apiUrl}/expense-claims`, request, {
      params: { employeeId },
    });
  }

  uploadClaimReceipt(claimId: number, employeeId: number, file: File): Observable<ClaimReceipt> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post<ClaimReceipt>(
      `${this.apiUrl}/expense-claims/${claimId}/receipts`,
      formData,
      { params: { employeeId } },
    );
  }

  submitExpenseClaim(claimId: number, employeeId: number): Observable<ExpenseClaim> {
    return this.http.patch<ExpenseClaim>(
      `${this.apiUrl}/expense-claims/${claimId}/submit`,
      null,
      { params: { employeeId } },
    );
  }

  getEmployeeClaims(employeeId: number): Observable<ExpenseClaim[]> {
    return this.http.get<ExpenseClaim[]>(`${this.apiUrl}/expense-claims`, {
      params: { employeeId },
    });
  }

  getManagerClaims(): Observable<ExpenseClaim[]> {
    return this.http.get<ExpenseClaim[]>(`${this.apiUrl}/expense-claims/manager`);
  }

  getManagerClaim(claimId: number): Observable<ExpenseClaim> {
    return this.http.get<ExpenseClaim>(
      `${this.apiUrl}/expense-claims/manager/${claimId}`,
    );
  }

  getFinanceClaim(claimId: number): Observable<ExpenseClaim> {
    return this.http.get<ExpenseClaim>(
      `${this.apiUrl}/expense-claims/finance/${claimId}`,
    );
  }

  getClaimReceipts(claimId: number, employeeId: number): Observable<ClaimReceipt[]> {
    return this.http.get<ClaimReceipt[]>(
      `${this.apiUrl}/expense-claims/${claimId}/receipts`,
      { params: { employeeId } },
    );
  }

  getCurrentApproval(claimId: number): Observable<ClaimApproval> {
    return this.http.get<ClaimApproval>(`${this.apiUrl}/claims/${claimId}/approval`);
  }

  getApprovalHistory(claimId: number): Observable<ApprovalHistoryEntry[]> {
    return this.http.get<ApprovalHistoryEntry[]>(
      `${this.apiUrl}/claims/${claimId}/approval/history`,
    );
  }

  recordClaimDecision(
    claimId: number,
    decision: ClaimApproval['decision'],
    comments: string,
  ): Observable<ClaimApproval> {
    return this.http.post<ClaimApproval>(`${this.apiUrl}/claims/${claimId}/approval`, {
      decision,
      comments,
    });
  }

  getReimbursements(): Observable<Reimbursement[]> {
    return this.http.get<Reimbursement[]>(`${this.apiUrl}/reimbursements`);
  }

  getReimbursement(reimbursementId: number): Observable<Reimbursement> {
    return this.http.get<Reimbursement>(`${this.apiUrl}/reimbursements/${reimbursementId}`);
  }

  getReimbursementByClaimId(claimId: number): Observable<Reimbursement> {
    return this.http.get<Reimbursement>(`${this.apiUrl}/reimbursements/claim/${claimId}`);
  }

  createReimbursement(claimId: number, employeeId: number): Observable<Reimbursement> {
    return this.http.post<Reimbursement>(`${this.apiUrl}/reimbursements`, {
      claimId,
      employeeId,
    });
  }

  verifyReimbursement(
    reimbursementId: number,
    approvedAmount: number,
  ): Observable<Reimbursement> {
    return this.http.put<Reimbursement>(
      `${this.apiUrl}/reimbursements/${reimbursementId}/verify`,
      null,
      { params: { approvedAmount } },
    );
  }

  rejectReimbursement(
    reimbursementId: number,
    reason: string,
  ): Observable<Reimbursement> {
    return this.http.put<Reimbursement>(
      `${this.apiUrl}/reimbursements/${reimbursementId}/reject`,
      null,
      { params: { reason } },
    );
  }

  getPaymentTransactions(reimbursementId: number): Observable<PaymentTransaction[]> {
    return this.http.get<PaymentTransaction[]>(
      `${this.apiUrl}/payment-transactions/reimbursement/${reimbursementId}`,
    ).pipe(
      map((transactions) =>
        transactions.map((transaction) => ({
          ...transaction,
          reimbursementId:
            transaction.reimbursement?.reimbursementId ?? reimbursementId,
        })),
      ),
    );
  }

  getAllPaymentTransactions(): Observable<PaymentTransaction[]> {
    return this.http.get<PaymentTransaction[]>(`${this.apiUrl}/payment-transactions`).pipe(
      map((transactions) =>
        transactions.map((transaction) => ({
          ...transaction,
          reimbursementId:
            transaction.reimbursement?.reimbursementId ?? transaction.reimbursementId,
        })),
      ),
    );
  }

  createPaymentTransaction(
    reimbursementId: number,
    transaction: Pick<PaymentTransaction, 'paymentMode' | 'transactionRef' | 'amount' | 'status'>,
  ): Observable<PaymentTransaction> {
    return this.http
      .post<PaymentTransaction>(
        `${this.apiUrl}/payment-transactions/${reimbursementId}`,
        transaction,
      )
      .pipe(
        map((createdTransaction) => ({
          ...createdTransaction,
          reimbursementId:
            createdTransaction.reimbursement?.reimbursementId ?? reimbursementId,
        })),
      );
  }

  downloadClaimReceipt(claimId: number, employeeId: number, receiptId: number): Observable<Blob> {
    return this.http.get(
      `${this.apiUrl}/expense-claims/${claimId}/receipts/${receiptId}/download`,
      { params: { employeeId }, responseType: 'blob' },
    );
  }

  getErrorMessage(error: unknown): string {
    if (!(error instanceof HttpErrorResponse)) {
      return 'The request could not be completed. Please try again.';
    }
    if (error.status === 0) {
      return 'The service is unavailable. Check that the API Gateway and required services are running.';
    }
    const body: unknown = error.error;
    if (body && typeof body === 'object' && 'detail' in body) {
      const detail = (body as { detail?: unknown }).detail;
      if (typeof detail === 'string' && detail.trim()) return detail;
    }
    if (typeof body === 'string' && body.trim()) return body;
    return `The service returned an error (${error.status}). Please try again.`;
  }
}
