import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { PendingClaims } from './pending-claims';
import { routes } from '../../app.routes';

describe('PendingClaims', () => {
  let component: PendingClaims;

  beforeEach(() => {
    component = new PendingClaims();
  });

  it('searches by claim ID, employee name, and description', () => {
    component.searchText = '2002';
    expect(component.filteredClaims.map((claim) => claim.claimId)).toEqual([2002]);

    component.searchText = 'aarav';
    expect(component.filteredClaims.map((claim) => claim.claimId)).toEqual([2001]);

    component.searchText = 'conference';
    expect(component.filteredClaims.map((claim) => claim.claimId)).toEqual([2002]);
  });

  it('filters by claim date and minimum and maximum amounts', () => {
    component.claimDateFilter = component.claims[0].claimDate;
    expect(component.filteredClaims.map((claim) => claim.claimId)).toEqual([2001]);

    component.claimDateFilter = '';
    component.minimumAmount = 3000;
    component.maximumAmount = 5000;
    expect(component.filteredClaims.map((claim) => claim.claimId)).toEqual([2001]);
  });

  it('clears all filters and calculates pending totals', () => {
    component.searchText = 'aarav';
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
    component.searchText = 'no matching employee';
    expect(component.filteredClaims).toHaveLength(0);
  });

  it('links each claim to its Claim Details route', async () => {
    await TestBed.configureTestingModule({
      imports: [PendingClaims],
      providers: [provideRouter(routes)],
    }).compileComponents();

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
