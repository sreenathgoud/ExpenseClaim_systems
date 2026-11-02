import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, Subject } from 'rxjs';
import { routes } from '../../app.routes';
import { EmployeeApiService } from '../../services/employee-api.service';
import { WorkflowApiService } from '../../services/workflow-api.service';
import { MyClaims } from './my-claims';

describe('MyClaims', () => {
  const claim = {
    claimId: 801,
    employeeId: 401,
    claimDescription: 'Business travel',
    claimDate: '2026-10-28',
    claimAmount: 125,
    status: 'SUBMITTED' as const,
    submittedAt: '2026-10-28T10:00:00',
    createdAt: '2026-10-28T09:00:00',
    items: [],
  };
  const reimbursement = {
    reimbursementId: 91,
    claimId: 801,
    verifiedBy: 601,
    financeStatus: 'VERIFIED' as const,
    rejectionReason: '',
    approvedAmount: 125,
    paymentStatus: 'COMPLETED' as const,
    createdAt: '2026-10-29T10:00:00',
    paidAt: '2026-10-30T12:00:00',
  };

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [MyClaims],
      providers: [
        provideRouter(routes),
        {
          provide: EmployeeApiService,
          useValue: {
            getCurrentEmployee: () => of({ employeeId: 401 }),
          },
        },
        {
          provide: WorkflowApiService,
          useValue: {
            getEmployeeClaims: () => of([claim]),
            getClaimReceipts: () => of([]),
            getCurrentApproval: () => of({
              approvalId: 71,
              claimId: 801,
              managerId: 501,
              decision: 'APPROVED',
              comments: '',
              decidedAt: '2026-10-29T09:00:00',
            }),
            getReimbursementByClaimId: () => of(reimbursement),
            getErrorMessage: () => 'Request failed',
          },
        },
      ],
    }).compileComponents();
  });

  it('loads claim approval and finance/payment statuses for the employee', () => {
    const fixture = TestBed.createComponent(MyClaims);
    fixture.detectChanges();

    const component = fixture.componentInstance;
    expect(component.isLoading).toBe(false);
    expect(component.claims[0].status).toBe('APPROVED');
    expect(component.claims[0].reimbursement?.financeStatus).toBe('VERIFIED');
    expect(component.claims[0].reimbursement?.paymentStatus).toBe('COMPLETED');
    expect(fixture.nativeElement.textContent).toContain('VERIFIED');
    expect(fixture.nativeElement.textContent).toContain('COMPLETED');
  });

  it('renders claims after asynchronous API responses complete', async () => {
    const employeeResponse = new Subject<{ employeeId: number }>();
    const claimsResponse = new Subject<typeof claim[]>();
    const employeeApi = {
      getCurrentEmployee: vi.fn(() => employeeResponse),
    };
    const workflowApi = {
      getEmployeeClaims: vi.fn(() => claimsResponse),
      getClaimReceipts: () => of([]),
      getCurrentApproval: () => of({
        approvalId: 71,
        claimId: 801,
        managerId: 501,
        decision: 'APPROVED' as const,
        comments: '',
        decidedAt: '2026-10-29T09:00:00',
      }),
      getReimbursementByClaimId: () => of(reimbursement),
      getErrorMessage: () => 'Request failed',
    };
    TestBed.overrideProvider(EmployeeApiService, { useValue: employeeApi });
    TestBed.overrideProvider(WorkflowApiService, { useValue: workflowApi });

    const fixture = TestBed.createComponent(MyClaims);
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Loading your claims');

    employeeResponse.next({ employeeId: 401 });
    claimsResponse.next([claim]);
    await fixture.whenStable();

    expect(fixture.componentInstance.isLoading).toBe(false);
    expect(fixture.nativeElement.textContent).toContain('Business travel');
    expect(fixture.nativeElement.textContent).not.toContain('Loading your claims');
  });
});
