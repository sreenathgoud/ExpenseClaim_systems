import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { vi } from 'vitest';
import { routes } from '../../app.routes';
import { VerifyClaims } from './verify-claims';

describe('VerifyClaims', () => {
  let component: VerifyClaims;

  beforeEach(() => {
    component = new VerifyClaims();
  });

  it('searches by reimbursement or claim ID and filters finance and payment status', () => {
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
    component.searchText = 'missing';
    component.financeStatusFilter = 'REJECTED';
    component.paymentStatusFilter = 'FAILED';
    component.clearFilters();
    expect(component.searchText).toBe('');
    expect(component.financeStatusFilter).toBe('');
    expect(component.paymentStatusFilter).toBe('');
    expect(component.filteredReimbursements).toHaveLength(5);
    expect(component.pendingCount).toBe(2);
    expect(component.verifiedCount).toBe(2);
    expect(component.rejectedCount).toBe(1);
  });

  it('validates approved amounts and records confirmation-backed verification', () => {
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
    expect(record.approvedAmount).toBe(1200);
    expect(record.financeStatus).toBe('VERIFIED');
    expect(record.verifiedBy).toBe(4001);
    expect(component.actionMessage).toContain('was verified');
    expect(component.selectedReimbursement).toBeNull();
  });

  it('requires a rejection reason and records a confirmed rejection', () => {
    const record = component.reimbursements.find((item) => item.reimbursementId === 7005)!;
    component.openVerification(record);
    component.rejectClaim();
    expect(component.validationMessage).toBe('A rejection reason is required.');
    expect(record.financeStatus).toBe('PENDING');

    component.rejectionReasonInput = 'Supporting document is unclear.';
    vi.spyOn(window, 'confirm').mockReturnValue(true);
    component.rejectClaim();
    expect(record.financeStatus).toBe('REJECTED');
    expect(record.rejectionReason).toBe('Supporting document is unclear.');
    expect(component.actionMessage).toContain('was rejected');
  });

  it('connects the dashboard route and reimbursement details navigation', async () => {
    await TestBed.configureTestingModule({
      imports: [VerifyClaims],
      providers: [provideRouter(routes)],
    }).compileComponents();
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
