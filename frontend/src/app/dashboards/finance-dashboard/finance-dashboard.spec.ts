import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { routes } from '../../app.routes';
import { Reimbursement, WorkflowApiService } from '../../services/workflow-api.service';
import { FinanceDashboard } from './finance-dashboard';

describe('FinanceDashboard', () => {
  const reimbursements: Reimbursement[] = [
    { reimbursementId: 7001, claimId: 2001, verifiedBy: 4001, financeStatus: 'VERIFIED', rejectionReason: '', approvedAmount: 1200, paymentStatus: 'COMPLETED', createdAt: '2026-10-20T10:00:00', paidAt: '2026-10-21T10:00:00' },
    { reimbursementId: 7002, claimId: 2002, verifiedBy: 4001, financeStatus: 'VERIFIED', rejectionReason: '', approvedAmount: 800, paymentStatus: 'COMPLETED', createdAt: '2026-10-20T10:00:00', paidAt: '2026-10-21T10:00:00' },
    { reimbursementId: 7003, claimId: 2003, verifiedBy: null, financeStatus: 'PENDING', rejectionReason: '', approvedAmount: null, paymentStatus: 'PENDING', createdAt: '2026-10-22T10:00:00', paidAt: null },
    { reimbursementId: 7004, claimId: 2004, verifiedBy: 4001, financeStatus: 'VERIFIED', rejectionReason: '', approvedAmount: 500, paymentStatus: 'PROCESSING', createdAt: '2026-10-22T10:00:00', paidAt: null },
    { reimbursementId: 7005, claimId: 2005, verifiedBy: 4001, financeStatus: 'REJECTED', rejectionReason: 'Unsupported expense', approvedAmount: null, paymentStatus: 'FAILED', createdAt: '2026-10-22T10:00:00', paidAt: null },
  ];

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [FinanceDashboard],
      providers: [
        provideRouter(routes),
        {
          provide: WorkflowApiService,
          useValue: {
            getReimbursements: () => of(reimbursements),
            getManagerClaim: (claimId: number) =>
              of({ claimId, claimAmount: 1500 }),
            getErrorMessage: () => 'Request failed',
          },
        },
      ],
    }).compileComponents();
  });

  it('loads reimbursement totals from the API', () => {
    const fixture = TestBed.createComponent(FinanceDashboard);
    fixture.detectChanges();
    const component = fixture.componentInstance;

    expect(component.reimbursements).toHaveLength(5);
    expect(component.pendingVerification.map((item) => item.reimbursementId)).toEqual([7003]);
    expect(component.verifiedCount).toBe(3);
    expect(component.rejectedCount).toBe(1);
    expect(component.completedPaymentsCount).toBe(2);
  });

  it('provides finance dashboard navigation from the sidebar', async () => {
    const fixture = TestBed.createComponent(FinanceDashboard);
    fixture.detectChanges();
    const link = fixture.nativeElement.querySelector('.menu-item.active') as HTMLAnchorElement | null;
    expect(link?.getAttribute('href')).toBe('/finance-dashboard');

    const router = TestBed.inject(Router);
    await router.navigateByUrl('/finance-dashboard');
    expect(router.url).toBe('/finance-dashboard');
  });
});
