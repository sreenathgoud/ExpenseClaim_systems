import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { routes } from '../../app.routes';
import { WorkflowApiService } from '../../services/workflow-api.service';
import { PendingClaims } from './pending-claims';

describe('PendingClaims', () => {
  const claims = [
    { claimId: 2001, employeeId: 101, claimDescription: 'Business travel', claimDate: '2026-10-22', claimAmount: 8000, status: 'SUBMITTED', submittedAt: new Date().toISOString(), createdAt: '2026-10-22T09:00:00', items: [] },
    { claimId: 2002, employeeId: 102, claimDescription: 'Conference expenses', claimDate: '2026-10-21', claimAmount: 3000, status: 'SUBMITTED', submittedAt: '2026-10-21T09:00:00', createdAt: '2026-10-21T09:00:00', items: [] },
    { claimId: 2003, employeeId: 103, claimDescription: 'Team accommodation', claimDate: '2026-10-20', claimAmount: 2000, status: 'SUBMITTED', submittedAt: '2026-10-20T09:00:00', createdAt: '2026-10-20T09:00:00', items: [] },
  ];

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [PendingClaims],
      providers: [
        provideRouter(routes),
        {
          provide: WorkflowApiService,
          useValue: {
            getManagerClaims: () => of(claims),
            getCurrentApproval: () =>
              throwError(() => new HttpErrorResponse({ status: 404 })),
            getErrorMessage: () => 'Request failed',
          },
        },
      ],
    }).compileComponents();
  });

  it('searches by claim ID, employee ID, and description', () => {
    const fixture = TestBed.createComponent(PendingClaims);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    component.searchText = '2002';
    expect(component.filteredClaims.map((claim) => claim.claimId)).toEqual([2002]);

    component.searchText = '101';
    expect(component.filteredClaims.map((claim) => claim.claimId)).toEqual([2001]);

    component.searchText = 'conference';
    expect(component.filteredClaims.map((claim) => claim.claimId)).toEqual([2002]);
  });

  it('filters by claim date and minimum and maximum amounts', () => {
    const fixture = TestBed.createComponent(PendingClaims);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    component.claimDateFilter = component.claims[0].claimDate;
    expect(component.filteredClaims.map((claim) => claim.claimId)).toEqual([2001]);

    component.claimDateFilter = '';
    component.minimumAmount = 3000;
    component.maximumAmount = 5000;
    expect(component.filteredClaims.map((claim) => claim.claimId)).toEqual([2002]);
  });

  it('clears all filters and calculates pending totals from loaded claims', () => {
    const fixture = TestBed.createComponent(PendingClaims);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    component.searchText = '101';
    component.claimDateFilter = component.claims[0].claimDate;
    component.minimumAmount = 1;
    component.maximumAmount = 5000;

    component.clearFilters();

    expect(component.searchText).toBe('');
    expect(component.claimDateFilter).toBe('');
    expect(component.minimumAmount).toBeNull();
    expect(component.maximumAmount).toBeNull();
    expect(component.filteredClaims).toHaveLength(3);
    expect(component.totalAmountPending).toBe(13000);
    expect(component.claimsSubmittedToday).toBe(1);
  });

  it('shows no claims when filters do not match', () => {
    const fixture = TestBed.createComponent(PendingClaims);
    fixture.detectChanges();
    fixture.componentInstance.searchText = 'no matching employee';
    expect(fixture.componentInstance.filteredClaims).toHaveLength(0);
  });

  it('links each claim to its Claim Details route', async () => {
    const fixture = TestBed.createComponent(PendingClaims);
    fixture.detectChanges();
    await fixture.whenStable();
    const detailsLink = fixture.nativeElement.querySelector(
      'a.btn-outline-primary',
    ) as HTMLAnchorElement | null;
    expect(detailsLink?.getAttribute('href')).toBe('/manager/claim-details/2001');

    const router = TestBed.inject(Router);
    await router.navigateByUrl('/manager/claim-details/2001');
    expect(router.url).toBe('/manager/claim-details/2001');
  });
});
