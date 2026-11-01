import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap } from '@angular/router';
import { of } from 'rxjs';
import { vi } from 'vitest';
import { Reimbursement, WorkflowApiService } from '../../services/workflow-api.service';
import { ReimbursementDetails } from './reimbursement-details';

describe('ReimbursementDetails', () => {
  let reimbursementId: string;
  const records: Record<number, Reimbursement> = {
    7001: { reimbursementId: 7001, claimId: 2001, verifiedBy: 4001, financeStatus: 'VERIFIED', rejectionReason: '', approvedAmount: 1200, paymentStatus: 'COMPLETED', createdAt: '2026-10-20T10:00:00', paidAt: '2026-10-21T10:00:00' },
    7005: { reimbursementId: 7005, claimId: 2005, verifiedBy: null, financeStatus: 'PENDING', rejectionReason: '', approvedAmount: null, paymentStatus: 'PENDING', createdAt: '2026-10-22T10:00:00', paidAt: null },
    7006: { reimbursementId: 7006, claimId: 2006, verifiedBy: 4001, financeStatus: 'VERIFIED', rejectionReason: '', approvedAmount: 800, paymentStatus: 'PENDING', createdAt: '2026-10-22T10:00:00', paidAt: null },
  };
  let workflowApi: {
    createPaymentTransaction: ReturnType<typeof vi.fn>;
    getReimbursement: ReturnType<typeof vi.fn>;
    getPaymentTransactions: ReturnType<typeof vi.fn>;
  };

  beforeEach(async () => {
    reimbursementId = '7001';
    workflowApi = {
      createPaymentTransaction: vi.fn(() => of({})),
      getReimbursement: vi.fn((id: number) => of(records[id])),
      getPaymentTransactions: vi.fn(() => of([])),
    };
    await TestBed.configureTestingModule({
      imports: [ReimbursementDetails],
      providers: [
        {
          provide: ActivatedRoute,
          useFactory: () => ({
            snapshot: { paramMap: convertToParamMap({ reimbursementId }) },
          }),
        },
        {
          provide: WorkflowApiService,
          useValue: {
            ...workflowApi,
            getPaymentTransactions: (id: number) =>
              of(
                id === 7001
                  ? [{
                      transactionId: 71,
                      reimbursementId: 7001,
                      paymentMode: 'BANK_TRANSFER',
                      transactionRef: 'TRANSFER-7001',
                      amount: 1200,
                      status: 'COMPLETED',
                      transactionDate: '2026-10-21T10:00:00',
                    }]
                  : [],
              ),
            getErrorMessage: () => 'Request failed',
          },
        },
      ],
    }).compileComponents();
  });

  it('displays reimbursement and payment information returned by the API', () => {
    const fixture = TestBed.createComponent(ReimbursementDetails);
    fixture.detectChanges();
    const content = fixture.nativeElement.textContent as string;
    expect(content).toContain('Reimbursement #7001');
    expect(content).toContain('BANK_TRANSFER');
    expect(content).toContain('TRANSFER-7001');
    expect(content).toContain('COMPLETED');
    expect(content).toContain('Payment Summary');
  });

  it('handles an API reimbursement with no transaction record', () => {
    reimbursementId = '7005';
    const fixture = TestBed.createComponent(ReimbursementDetails);
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain(
      'No payment transactions have been recorded for this reimbursement.',
    );
    expect(fixture.componentInstance.transactions).toHaveLength(0);
  });

  it('records a manually issued payment only after explicit confirmation', () => {
    reimbursementId = '7006';
    const fixture = TestBed.createComponent(ReimbursementDetails);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    component.reimbursement = records[7006];
    component.amount = 800;
    component.transactionStatus = 'COMPLETED';
    const confirmation = vi.spyOn(window, 'confirm').mockReturnValue(false);

    component.recordPayment();
    expect(confirmation).toHaveBeenCalled();
    expect(workflowApi.createPaymentTransaction).not.toHaveBeenCalled();

    confirmation.mockReturnValue(true);
    component.recordPayment();

    expect(workflowApi.createPaymentTransaction).toHaveBeenCalledWith(7006, {
      paymentMode: 'BANK_TRANSFER',
      transactionRef: null,
      amount: 800,
      status: 'COMPLETED',
    });
    expect(component.actionMessage).toContain('No funds were transferred');
  });
});
