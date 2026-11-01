import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap } from '@angular/router';
import { ReimbursementDetails } from './reimbursement-details';

describe('ReimbursementDetails', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ReimbursementDetails],
      providers: [{
        provide: ActivatedRoute,
        useValue: { snapshot: { paramMap: convertToParamMap({ reimbursementId: '7001' }) } },
      }],
    }).compileComponents();
  });

  it('displays reimbursement, transaction, and payment summary sample data', () => {
    const fixture = TestBed.createComponent(ReimbursementDetails);
    fixture.detectChanges();
    const content = fixture.nativeElement.textContent as string;
    expect(content).toContain('Reimbursement #7001');
    expect(content).toContain('BANK_TRANSFER');
    expect(content).toContain('SAMPLE-TRANSFER-7001');
    expect(content).toContain('COMPLETED');
    expect(content).toContain('Payment Summary');
  });

  it('handles a sample reimbursement with no transaction record', async () => {
    TestBed.resetTestingModule();
    await TestBed.configureTestingModule({
      imports: [ReimbursementDetails],
      providers: [{
        provide: ActivatedRoute,
        useValue: { snapshot: { paramMap: convertToParamMap({ reimbursementId: '7005' }) } },
      }],
    }).compileComponents();
    const fixture = TestBed.createComponent(ReimbursementDetails);
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('No sample payment transaction is available');
  });
});
