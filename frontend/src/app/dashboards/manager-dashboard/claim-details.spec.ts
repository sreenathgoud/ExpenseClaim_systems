import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap } from '@angular/router';
import { of, throwError } from 'rxjs';
import { vi } from 'vitest';
import {
  ClaimApproval,
  Reimbursement,
  WorkflowApiService,
} from '../../services/workflow-api.service';
import { ClaimDetails } from './claim-details';

describe('ClaimDetails', () => {
  let component: ClaimDetails;
  let workflowApi: {
    recordClaimDecision: ReturnType<typeof vi.fn>;
    getReimbursementByClaimId: ReturnType<typeof vi.fn>;
    createReimbursement: ReturnType<typeof vi.fn>;
  };

  beforeEach(async () => {
    workflowApi = {
      recordClaimDecision: vi.fn(
        (claimId: number, decision: ClaimApproval['decision'], comments: string) =>
          of({
            approvalId: 9,
            claimId,
            managerId: 42,
            decision,
            comments,
            decidedAt: '2026-10-22T12:00:00',
          }),
      ),
      getReimbursementByClaimId: vi.fn(() =>
        throwError(() => new HttpErrorResponse({ status: 404 })),
      ),
      createReimbursement: vi.fn((claimId: number) =>
        of({
          reimbursementId: 7010,
          claimId,
          verifiedBy: null,
          financeStatus: 'PENDING',
          rejectionReason: '',
          approvedAmount: null,
          paymentStatus: 'PENDING',
          createdAt: '2026-10-22T12:00:00',
          paidAt: null,
        } satisfies Reimbursement),
      ),
    };
    await TestBed.configureTestingModule({
      imports: [ClaimDetails],
      providers: [
        {
          provide: ActivatedRoute,
          useValue: {
            snapshot: { paramMap: convertToParamMap({ claimId: '2001' }) },
          },
        },
        {
          provide: WorkflowApiService,
          useValue: {
            ...workflowApi,
            getManagerClaim: () =>
              of({
                claimId: 2001,
                employeeId: 101,
                claimDescription: 'Business travel',
                claimDate: '2026-10-20',
                claimAmount: 2500,
                status: 'SUBMITTED',
                submittedAt: '2026-10-20T10:00:00',
                createdAt: '2026-10-20T10:00:00',
                items: [],
              }),
            getClaimReceipts: () =>
              of([{ receiptId: 91, claimId: 2001, filePath: '/receipt.pdf', fileName: 'receipt.pdf' }]),
            getApprovalHistory: () => of([]),
            getCurrentApproval: () =>
              throwError(() => new HttpErrorResponse({ status: 404 })),
            getErrorMessage: () => 'Request failed',
          },
        },
      ],
    }).compileComponents();

    const fixture = TestBed.createComponent(ClaimDetails);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('loads the claim selected by route parameter and opens receipt preview', () => {
    expect(component.claim?.claimId).toBe(2001);
    const receipt = component.claim?.receipts[0];
    expect(receipt).toBeDefined();
    if (!receipt) {
      throw new Error('The API receipt response should include a receipt.');
    }

    component.viewReceipt(receipt);
    expect(component.selectedReceipt).toBe(receipt);
    component.closeReceiptPreview();
    expect(component.selectedReceipt).toBeNull();
  });

  it('records an approval through the API after confirmation', () => {
    const confirmation = vi.spyOn(window, 'confirm').mockReturnValue(true);

    component.approveClaim();

    expect(confirmation).toHaveBeenCalled();
    expect(workflowApi.recordClaimDecision).toHaveBeenCalledWith(2001, 'APPROVED', '');
    expect(component.claim?.status).toBe('APPROVED');
    expect(component.claim?.approval?.decision).toBe('APPROVED');
    expect(component.claim?.history).toHaveLength(1);
    expect(component.actionMessage).toContain('approved');
    expect(workflowApi.getReimbursementByClaimId).toHaveBeenCalledWith(2001);
    expect(workflowApi.createReimbursement).toHaveBeenCalledWith(2001, 101);
  });

  it('requires a rejection reason and a confirmation before rejecting', () => {
    const confirmation = vi.spyOn(window, 'confirm').mockReturnValue(true);

    component.rejectClaim();
    expect(component.rejectionError).toContain('required');
    expect(confirmation).not.toHaveBeenCalled();
    expect(component.claim?.status).toBe('SUBMITTED');

    component.rejectionReason = 'Missing itemized receipt';
    confirmation.mockReturnValue(false);
    component.rejectClaim();
    expect(component.claim?.status).toBe('SUBMITTED');

    confirmation.mockReturnValue(true);
    component.rejectClaim();
    expect(workflowApi.recordClaimDecision).toHaveBeenCalledWith(
      2001,
      'REJECTED',
      'Missing itemized receipt',
    );
    expect(component.claim?.status).toBe('REJECTED');
    expect(component.claim?.approval?.comments).toBe('Missing itemized receipt');
    expect(component.claim?.history[0].decision).toBe('REJECTED');
    expect(component.actionMessage).toContain('rejected');
  });
});
