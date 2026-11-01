import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { vi } from 'vitest';
import { AuthenticationService } from '../../auth/authentication.service';
import { routes } from '../../app.routes';
import { Reimbursement, WorkflowApiService } from '../../services/workflow-api.service';
import { VerifyClaims } from './verify-claims';

describe('VerifyClaims', () => {
  let reimbursements: Reimbursement[];
  let workflowApi: {
    getReimbursements: ReturnType<typeof vi.fn>;
    getManagerClaim: ReturnType<typeof vi.fn>;
    verifyReimbursement: ReturnType<typeof vi.fn>;
    rejectReimbursement: ReturnType<typeof vi.fn>;
    getErrorMessage: ReturnType<typeof vi.fn>;
  };

  beforeEach(async () => {
    reimbursements = [
      { reimbursementId: 7001, claimId: 2001, verifiedBy: 4001, financeStatus: 'VERIFIED', rejectionReason: '', approvedAmount: 1200, paymentStatus: 'COMPLETED', createdAt: '2026-10-20T10:00:00', paidAt: '2026-10-21T10:00:00' },
      { reimbursementId: 7002, claimId: 2002, verifiedBy: 4001, financeStatus: 'VERIFIED', rejectionReason: '', approvedAmount: 800, paymentStatus: 'COMPLETED', createdAt: '2026-10-20T10:00:00', paidAt: '2026-10-21T10:00:00' },
      { reimbursementId: 7003, claimId: 2003, verifiedBy: null, financeStatus: 'PENDING', rejectionReason: '', approvedAmount: null, paymentStatus: 'PENDING', createdAt: '2026-10-22T10:00:00', paidAt: null },
      { reimbursementId: 7004, claimId: 2004, verifiedBy: 4001, financeStatus: 'VERIFIED', rejectionReason: '', approvedAmount: 500, paymentStatus: 'PROCESSING', createdAt: '2026-10-22T10:00:00', paidAt: null },
      { reimbursementId: 7005, claimId: 2006, verifiedBy: null, financeStatus: 'PENDING', rejectionReason: '', approvedAmount: null, paymentStatus: 'FAILED', createdAt: '2026-10-22T10:00:00', paidAt: null },
    ];
    workflowApi = {
      getReimbursements: vi.fn(() => of(reimbursements)),
      getManagerClaim: vi.fn((claimId: number) => of({ claimId, claimAmount: 1500 })),
      verifyReimbursement: vi.fn((id: number, verifiedBy: number, approvedAmount: number) =>
        of({
          ...reimbursements.find((item) => item.reimbursementId === id)!,
          financeStatus: 'VERIFIED',
          verifiedBy,
          approvedAmount,
        }),
      ),
      rejectReimbursement: vi.fn((id: number, verifiedBy: number, rejectionReason: string) =>
        of({
          ...reimbursements.find((item) => item.reimbursementId === id)!,
          financeStatus: 'REJECTED',
          verifiedBy,
          rejectionReason,
        }),
      ),
      getErrorMessage: vi.fn(() => 'Request failed'),
    };
    await TestBed.configureTestingModule({
      imports: [VerifyClaims],
      providers: [
        provideRouter(routes),
        { provide: WorkflowApiService, useValue: workflowApi },
        { provide: AuthenticationService, useValue: { getUserId: () => 4001 } },
      ],
    }).compileComponents();
  });

  it('searches by reimbursement or claim ID and filters finance and payment status', () => {
    const fixture = TestBed.createComponent(VerifyClaims);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    component.searchText = '7003';
    expect(component.filteredReimbursements.map((record) => record.reimbursementId)).toEqual([7003]);

    component.searchText = '2006';
    expect(component.filteredReimbursements.map((record) => record.reimbursementId)).toEqual([7005]);

    component.searchText = '';
    component.financeStatusFilter = 'VERIFIED';
    component.paymentStatusFilter = 'PROCESSING';
    expect(component.filteredReimbursements.map((record) => record.reimbursementId)).toEqual([7004]);
  });

  it('clears filters and calculates finance status summaries', () => {
    const fixture = TestBed.createComponent(VerifyClaims);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    component.searchText = 'missing';
    component.financeStatusFilter = 'REJECTED';
    component.paymentStatusFilter = 'FAILED';
    component.clearFilters();
    expect(component.searchText).toBe('');
    expect(component.financeStatusFilter).toBe('');
    expect(component.paymentStatusFilter).toBe('');
    expect(component.filteredReimbursements).toHaveLength(5);
    expect(component.pendingCount).toBe(2);
    expect(component.verifiedCount).toBe(3);
    expect(component.rejectedCount).toBe(0);
  });

  it('validates approved amounts and records confirmation-backed verification', () => {
    const fixture = TestBed.createComponent(VerifyClaims);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    const record = component.reimbursements.find((item) => item.reimbursementId === 7003)!;
    component.openVerification(record);
    component.approvedAmountInput = 0;
    component.verifyClaim();
    expect(component.validationMessage).toContain('greater than zero');
    expect(record.financeStatus).toBe('PENDING');

    component.approvedAmountInput = record.claimAmount + 1;
    component.verifyClaim();
    expect(component.validationMessage).toContain('cannot exceed');
    expect(record.financeStatus).toBe('PENDING');

    component.approvedAmountInput = 1200;
    vi.spyOn(window, 'confirm').mockReturnValue(true);
    component.verifyClaim();
    expect(workflowApi.verifyReimbursement).toHaveBeenCalledWith(7003, 4001, 1200);
    expect(record.approvedAmount).toBe(1200);
    expect(record.financeStatus).toBe('VERIFIED');
    expect(record.verifiedBy).toBe(4001);
    expect(component.actionMessage).toContain('was verified');
    expect(component.selectedReimbursement).toBeNull();
  });

  it('requires a rejection reason and records a confirmed rejection', () => {
    const fixture = TestBed.createComponent(VerifyClaims);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    const record = component.reimbursements.find((item) => item.reimbursementId === 7005)!;
    component.openVerification(record);
    component.rejectClaim();
    expect(component.validationMessage).toBe('A rejection reason is required.');
    expect(record.financeStatus).toBe('PENDING');

    component.rejectionReasonInput = 'Supporting document is unclear.';
    vi.spyOn(window, 'confirm').mockReturnValue(true);
    component.rejectClaim();
    expect(workflowApi.rejectReimbursement).toHaveBeenCalledWith(
      7005,
      4001,
      'Supporting document is unclear.',
    );
    expect(record.financeStatus).toBe('REJECTED');
    expect(record.rejectionReason).toBe('Supporting document is unclear.');
    expect(component.actionMessage).toContain('was rejected');
  });

  it('connects the dashboard route and reimbursement details navigation', async () => {
    const fixture = TestBed.createComponent(VerifyClaims);
    fixture.detectChanges();
    const detailsLink = fixture.nativeElement.querySelector(
      'a[href="/finance/reimbursement-details/7001"]',
    ) as HTMLAnchorElement | null;
    expect(detailsLink).toBeTruthy();

    const router = TestBed.inject(Router);
    await router.navigateByUrl('/finance/reimbursement-details/7001');
    expect(router.url).toBe('/finance/reimbursement-details/7001');
  });
});
