import { CommonModule } from '@angular/common';
import { Component } from '@angular/core';
import { FormsModule, NgForm } from '@angular/forms';
import { RouterLink } from '@angular/router';

interface ExpenseItem {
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
export class SubmitExpense {
  claimDescription = '';
  expenseItems: ExpenseItem[] = [this.createExpenseItem()];
  receipts: File[] = [];
  receiptError = '';
  submissionMessage = '';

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
    if (!(input instanceof HTMLInputElement)) {
      return;
    }

    this.receiptError = '';
    for (const file of Array.from(input.files ?? [])) {
      if (this.isAllowedReceipt(file)) {
        this.receipts.push(file);
      } else {
        this.receiptError = 'Choose a PDF, JPG, or PNG file.';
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
    if (form.invalid || this.receiptError) {
      form.control.markAllAsTouched();
      this.submissionMessage = 'Please complete the required fields and correct any invalid receipts.';
      return;
    }

    this.submissionMessage = 'The form is valid. Backend submission is not connected yet.';
  }

  private createExpenseItem(): ExpenseItem {
    return {
      categoryId: null,
      description: '',
      amount: null,
      expenseDate: '',
    };
  }

  private isAllowedReceipt(file: File): boolean {
    return /\.(pdf|jpe?g|png)$/i.test(file.name);
  }
}
