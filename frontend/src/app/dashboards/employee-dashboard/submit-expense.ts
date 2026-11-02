import { CommonModule } from '@angular/common';
import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { FormsModule, NgForm } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { concatMap, finalize, from, map, switchMap, tap, toArray } from 'rxjs';
import { AuthenticationService } from '../../auth/authentication.service';
import { EmployeeApiService } from '../../services/employee-api.service';
import {
  ExpenseCategory,
  ExpenseItemRequest,
  WorkflowApiService,
} from '../../services/workflow-api.service';

interface ExpenseItemForm {
  categoryId: number | null;
  description: string;
  amount: number | null;
  expenseDate: string;
}

@Component({
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  selector: 'app-submit-expense',
  styleUrl: './submit-expense.css',
  templateUrl: './submit-expense.html',
})
export class SubmitExpense implements OnInit {
  private readonly employeeApi = inject(EmployeeApiService);
  private readonly workflowApi = inject(WorkflowApiService);
  private readonly authentication = inject(AuthenticationService);
  private readonly router = inject(Router);
  private readonly changeDetector = inject(ChangeDetectorRef);

  employeeId: number | null = null;
  categories: ExpenseCategory[] = [];
  isLoading = true;
  isSubmitting = false;
  loadError = '';
  readonly maxClaimDate = this.today();
  claimDate = this.maxClaimDate;
  claimDescription = '';
  expenseItems: ExpenseItemForm[] = [this.createExpenseItem()];
  receipts: File[] = [];
  receiptError = '';
  submissionMessage = '';

  ngOnInit(): void {
    this.employeeApi.getCurrentEmployee().subscribe({
      next: (employee) => {
        this.employeeId = employee.employeeId;
        this.isLoading = false;
        this.changeDetector.markForCheck();
      },
      error: (error: unknown) => {
        this.loadError = this.employeeApi.getErrorMessage(error);
        this.isLoading = false;
        this.changeDetector.markForCheck();
      },
    });
    this.workflowApi.getExpenseCategories().subscribe({
      next: (categories) => {
        this.categories = categories;
        this.changeDetector.markForCheck();
      },
      error: (error: unknown) => {
        this.loadError = this.workflowApi.getErrorMessage(error);
        this.changeDetector.markForCheck();
      },
    });
  }

  get totalAmount(): number {
    const totalCents = this.expenseItems.reduce(
      (total, item) => total + Math.round((item.amount ?? 0) * 100),
      0,
    );
    return totalCents / 100;
  }

  addExpenseItem(): void {
    this.expenseItems.push(this.createExpenseItem());
    this.submissionMessage = '';
  }

  removeExpenseItem(index: number): void {
    if (this.expenseItems.length > 1) {
      this.expenseItems.splice(index, 1);
      this.submissionMessage = '';
    }
  }

  addReceipts(event: Event): void {
    const input = event.target;
    if (!(input instanceof HTMLInputElement)) return;

    this.receiptError = '';
    for (const file of Array.from(input.files ?? [])) {
      if (this.isAllowedReceipt(file)) {
        this.receipts.push(file);
      } else {
        this.receiptError = 'Choose a PDF, JPG, or PNG file no larger than 5 MB.';
      }
    }
    input.value = '';
  }

  removeReceipt(index: number): void {
    this.receipts.splice(index, 1);
    this.receiptError = '';
  }

  submitClaim(form: NgForm): void {
    this.submissionMessage = '';
    const employeeId = this.employeeId;
    if (form.invalid || this.receiptError || this.receipts.length === 0 || employeeId === null) {
      form.control.markAllAsTouched();
      this.submissionMessage =
        this.receipts.length === 0
          ? 'Upload at least one receipt before submitting the claim.'
          : 'Please complete the required fields and correct any invalid receipts.';
      return;
    }
    if (this.isSubmitting) return;

    const items: ExpenseItemRequest[] = [];
    for (const item of this.expenseItems) {
      if (item.categoryId === null || item.amount === null) {
        this.submissionMessage = 'Select a category and enter an amount for each expense item.';
        return;
      }
      items.push({
        categoryId: item.categoryId,
        description: item.description.trim(),
        amount: item.amount,
        expenseDate: item.expenseDate,
      });
    }
    let createdClaimId: number | null = null;
    this.isSubmitting = true;
    this.workflowApi
      .createExpenseClaim(
        {
          claimDescription: this.claimDescription.trim(),
          claimDate: this.claimDate,
          items,
        },
        employeeId,
      )
      .pipe(
        tap((claim) => (createdClaimId = claim.claimId)),
        switchMap((claim) =>
          from(this.receipts).pipe(
            concatMap((file) =>
              this.workflowApi.uploadClaimReceipt(claim.claimId, employeeId, file),
            ),
            toArray(),
            map(() => claim),
          ),
        ),
        switchMap((claim) => this.workflowApi.submitExpenseClaim(claim.claimId, employeeId)),
        finalize(() => (this.isSubmitting = false)),
      )
      .subscribe({
        next: (claim) => {
          this.submissionMessage = `Claim #${claim.claimId} was submitted for approval.`;
          this.claimDescription = '';
          this.claimDate = this.today();
          this.expenseItems = [this.createExpenseItem()];
          this.receipts = [];
          form.resetForm();
          this.changeDetector.markForCheck();
        },
        error: (error: unknown) => {
          const detail = this.workflowApi.getErrorMessage(error);
          this.submissionMessage =
            createdClaimId === null
              ? detail
              : `Claim draft #${createdClaimId} was saved, but could not be submitted. ${detail}`;
          this.changeDetector.markForCheck();
        },
      });
  }

  logout(): void {
    this.authentication.clearSession();
    void this.router.navigateByUrl('/');
  }

  private createExpenseItem(): ExpenseItemForm {
    return {
      categoryId: null,
      description: '',
      amount: null,
      expenseDate: '',
    };
  }

  private isAllowedReceipt(file: File): boolean {
    return (
      /\.(pdf|jpe?g|png)$/i.test(file.name) &&
      file.size <= 5 * 1024 * 1024 &&
      ['application/pdf', 'image/jpeg', 'image/png'].includes(file.type)
    );
  }

  private today(): string {
    const date = new Date();
    return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`;
  }
}
