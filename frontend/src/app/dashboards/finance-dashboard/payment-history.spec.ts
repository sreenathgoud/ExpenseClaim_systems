import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { routes } from '../../app.routes';
import { PaymentTransaction, WorkflowApiService } from '../../services/workflow-api.service';
import { PaymentHistory } from './payment-history';

describe('PaymentHistory', () => {
  const transactions: PaymentTransaction[] = [
    {
      transactionId: 701,
      reimbursementId: 7001,
      paymentMode: 'BANK_TRANSFER',
      transactionRef: 'TX-7001',
      amount: 1200,
      status: 'COMPLETED',
      transactionDate: '2026-10-21T10:00:00',
    },
    {
      transactionId: 702,
      reimbursementId: 7002,
      paymentMode: 'UPI',
      transactionRef: 'TX-7002',
      amount: 800,
      status: 'PENDING',
      transactionDate: '2026-10-22T10:00:00',
    },
  ];
  const getAllPaymentTransactions = vi.fn(() => of(transactions));

  beforeEach(async () => {
    getAllPaymentTransactions.mockClear();
    await TestBed.configureTestingModule({
      imports: [PaymentHistory],
      providers: [
        provideRouter(routes),
        {
          provide: WorkflowApiService,
          useValue: {
            getAllPaymentTransactions,
            getErrorMessage: () => 'Request failed',
          },
        },
      ],
    }).compileComponents();
  });

  it('loads and displays payment transactions newest first with reimbursement links', () => {
    const fixture = TestBed.createComponent(PaymentHistory);
    fixture.detectChanges();

    expect(getAllPaymentTransactions).toHaveBeenCalledOnce();
    expect(fixture.componentInstance.transactions.map((transaction) => transaction.transactionId))
      .toEqual([702, 701]);
    expect(fixture.nativeElement.textContent).toContain('TX-7001');
    expect(fixture.nativeElement.textContent).toContain('COMPLETED');
    expect(
      fixture.nativeElement.querySelector(
        'a[href="/finance/reimbursement-details/7001"]',
      ),
    ).toBeTruthy();
  });

  it('filters by transaction details, status, and payment mode', () => {
    const fixture = TestBed.createComponent(PaymentHistory);
    fixture.detectChanges();
    const component = fixture.componentInstance;

    component.searchText = 'TX-7001';
    expect(component.filteredTransactions.map((transaction) => transaction.transactionId))
      .toEqual([701]);

    component.searchText = '';
    component.statusFilter = 'COMPLETED';
    component.paymentModeFilter = 'BANK_TRANSFER';
    expect(component.filteredTransactions.map((transaction) => transaction.transactionId))
      .toEqual([701]);
  });

  it('clears the session and navigates to login from the logout link', async () => {
    const fixture = TestBed.createComponent(PaymentHistory);
    fixture.detectChanges();
    sessionStorage.setItem('expense-claim.access-token', 'test-token');
    sessionStorage.setItem('expense-claim.user-id', '1');

    (fixture.nativeElement.querySelector('a[href="/"]') as HTMLAnchorElement).click();
    await fixture.whenStable();

    expect(sessionStorage.getItem('expense-claim.access-token')).toBeNull();
    expect(sessionStorage.getItem('expense-claim.user-id')).toBeNull();
    expect(TestBed.inject(Router).url).toBe('/');
  });
});
