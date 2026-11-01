import { FinanceDashboard } from './finance-dashboard';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { routes } from '../../app.routes';

describe('FinanceDashboard', () => {
  let component: FinanceDashboard;

  beforeEach(() => {
    component = new FinanceDashboard();
  });

  it('shows sample finance totals and only pending reimbursements for verification', () => {
    expect(component.reimbursements).toHaveLength(5);
    expect(component.pendingVerification.map((item) => item.reimbursementId)).toEqual([7003, 7005]);
    expect(component.verifiedCount).toBe(2);
    expect(component.rejectedCount).toBe(1);
    expect(component.completedPaymentsCount).toBe(2);
  });

  it('provides finance dashboard navigation from the sidebar', async () => {
    await TestBed.configureTestingModule({
      imports: [FinanceDashboard],
      providers: [provideRouter(routes)],
    }).compileComponents();
    const fixture = TestBed.createComponent(FinanceDashboard);
    fixture.detectChanges();
    const link = fixture.nativeElement.querySelector('.menu-item.active') as HTMLAnchorElement | null;
    expect(link?.getAttribute('href')).toBe('/finance-dashboard');

    const router = TestBed.inject(Router);
    await router.navigateByUrl('/finance-dashboard');
    expect(router.url).toBe('/finance-dashboard');
  });
});
