import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { ApprovalHistory } from './approval-history';
import { routes } from '../../app.routes';

describe('ApprovalHistory', () => {
  let component: ApprovalHistory;

  beforeEach(() => {
    component = new ApprovalHistory();
  });

  it('searches by claim ID or employee name and filters by decision and date', () => {
    component.searchText = '2004';
    expect(component.filteredRecords.map((record) => record.claimId)).toEqual([2004]);

    component.searchText = 'mei';
    expect(component.filteredRecords.map((record) => record.claimId)).toEqual([1998]);

    component.searchText = '';
    component.decisionFilter = 'APPROVED';
    component.decisionDateFilter = '2026-10-22';
    expect(component.filteredRecords.map((record) => record.claimId)).toEqual([2003]);
  });

  it('clears filters, calculates summary totals, and opens and closes details', () => {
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
    await TestBed.configureTestingModule({
      imports: [ApprovalHistory],
      providers: [provideRouter(routes)],
    }).compileComponents();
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
      'Business travel expenses verified.',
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
