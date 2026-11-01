import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap } from '@angular/router';
import { vi } from 'vitest';
import { ClaimDetails } from './claim-details';

describe('ClaimDetails', () => {
  let component: ClaimDetails;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ClaimDetails],
      providers: [
        {
          provide: ActivatedRoute,
          useValue: {
            snapshot: {
              paramMap: convertToParamMap({ claimId: '2001' }),
            },
          },
        },
      ],
    }).compileComponents();

    const fixture = TestBed.createComponent(ClaimDetails);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('loads the sample claim selected by route parameter and opens receipt preview', () => {
    expect(component.claim?.claimId).toBe(2001);
    const receipt = component.claim?.receipts[0];
    expect(receipt).toBeDefined();
    if (!receipt) {
      throw new Error('Sample receipt is expected for claim 2001.');
    }

    component.viewReceipt(receipt);
    expect(component.selectedReceipt).toBe(receipt);
    component.closeReceiptPreview();
    expect(component.selectedReceipt).toBeNull();
  });

  it('approves after confirmation and updates the sample decision records', () => {
    const confirmation = vi.spyOn(window, 'confirm').mockReturnValue(true);

    component.approveClaim();

    expect(confirmation).toHaveBeenCalled();
    expect(component.claim?.status).toBe('APPROVED');
    expect(component.claim?.approval?.decision).toBe('APPROVED');
    expect(component.claim?.history).toHaveLength(1);
    expect(component.actionMessage).toContain('approved');
  });

  it('requires a rejection reason and a confirmation before rejecting', () => {
    const confirmation = vi.spyOn(window, 'confirm').mockReturnValue(true);

    component.rejectClaim();
    expect(component.rejectionError).toContain('required');
    expect(confirmation).not.toHaveBeenCalled();
    expect(component.claim?.status).toBe('PENDING');

    component.rejectionReason = 'Missing itemized receipt';
    confirmation.mockReturnValue(false);
    component.rejectClaim();
    expect(component.claim?.status).toBe('PENDING');

    confirmation.mockReturnValue(true);
    component.rejectClaim();
    expect(component.claim?.status).toBe('REJECTED');
    expect(component.claim?.approval?.comments).toBe('Missing itemized receipt');
    expect(component.claim?.history[0].decision).toBe('REJECTED');
    expect(component.actionMessage).toContain('rejected');
  });
});
