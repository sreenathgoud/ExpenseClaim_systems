import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { routes } from '../../app.routes';
import { WorkflowApiService } from '../../services/workflow-api.service';
import { ApprovalHistory } from './approval-history';

describe('ApprovalHistory', () => {
  const claims = [
    { claimId: 2001, employeeId: 1, claimDescription: 'Project accommodation', claimDate: '2026-10-20', claimAmount: 2500, status: 'APPROVED', submittedAt: '2026-10-20T10:00:00', createdAt: '2026-10-20T10:00:00', items: [] },
    { claimId: 1998, employeeId: 3, claimDescription: 'Office supplies', claimDate: '2026-10-21', claimAmount: 500, status: 'APPROVED', submittedAt: '2026-10-21T10:00:00', createdAt: '2026-10-21T10:00:00', items: [] },
    { claimId: 2003, employeeId: 2, claimDescription: 'Business travel', claimDate: '2026-10-22', claimAmount: 1800, status: 'REJECTED', submittedAt: '2026-10-22T10:00:00', createdAt: '2026-10-22T10:00:00', items: [] },
  ];
  const histories = {
    2001: [{ historyId: 11, claimId: 2001, managerId: 42, decision: 'APPROVED', comments: 'Project accommodation approved.', actionAt: '2026-10-20T12:00:00' }],
    1998: [{ historyId: 12, claimId: 1998, managerId: 42, decision: 'APPROVED', comments: 'Office supplies approved.', actionAt: '2026-10-21T12:00:00' }],
    2003: [{ historyId: 13, claimId: 2003, managerId: 42, decision: 'REJECTED', comments: 'Business travel expenses verified.', actionAt: '2026-10-22T12:00:00' }],
  };

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ApprovalHistory],
      providers: [
        provideRouter(routes),
        {
          provide: WorkflowApiService,
          useValue: {
            getManagerClaims: () => of(claims),
            getApprovalHistory: (claimId: number) => of(histories[claimId as keyof typeof histories] ?? []),
            getErrorMessage: () => 'Request failed',
          },
        },
      ],
    }).compileComponents();
  });

  it('searches by claim ID or employee ID and filters by decision and date', () => {
    const fixture = TestBed.createComponent(ApprovalHistory);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    component.searchText = '2003';
    expect(component.filteredRecords.map((record) => record.claimId)).toEqual([2003]);

    component.searchText = 'Employee #3';
    expect(component.filteredRecords.map((record) => record.claimId)).toEqual([1998]);

    component.searchText = '';
    component.decisionFilter = 'APPROVED';
    component.decisionDateFilter = '2026-10-21';
    expect(component.filteredRecords.map((record) => record.claimId)).toEqual([1998]);
  });

  it('clears filters, calculates summary totals, and opens and closes details', () => {
    const fixture = TestBed.createComponent(ApprovalHistory);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    component.searchText = 'missing';
    component.decisionFilter = 'REJECTED';
    component.decisionDateFilter = '2026-10-01';
    component.clearFilters();

    expect(component.filteredRecords).toHaveLength(3);
    expect(component.approvedCount).toBe(2);
    expect(component.rejectedCount).toBe(1);

    component.viewDetails(component.records[0]);
    expect(component.selectedRecord?.claimDescription).toBe('Project accommodation');
    component.closeDetails();
    expect(component.selectedRecord).toBeNull();
  });

  it('links from the manager sidebar and preserves the claim details route', async () => {
    const fixture = TestBed.createComponent(ApprovalHistory);
    fixture.detectChanges();
    const historyLink = fixture.nativeElement.querySelector(
      '.menu-item.active',
    ) as HTMLAnchorElement | null;
    expect(historyLink?.getAttribute('href')).toBe('/manager/approval-history');

    const viewButton = fixture.nativeElement.querySelector(
      '.table tbody button',
    ) as HTMLButtonElement | null;
    viewButton?.click();
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('[role="dialog"]')?.textContent).toContain(
      'Project accommodation approved.',
    );
    const closeButton = fixture.nativeElement.querySelector(
      '.details-panel .btn-close',
    ) as HTMLButtonElement | null;
    closeButton?.click();
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('[role="dialog"]')).toBeNull();

    const router = TestBed.inject(Router);
    await router.navigateByUrl('/manager/claim-details/2001');
    expect(router.url).toBe('/manager/claim-details/2001');
  });
});
