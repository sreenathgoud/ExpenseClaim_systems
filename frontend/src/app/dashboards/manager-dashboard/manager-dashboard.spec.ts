import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { ManagerDashboard } from './manager-dashboard';
import { routes } from '../../app.routes';

describe('ManagerDashboard', () => {
  let component: ManagerDashboard;
  let fixture: ComponentFixture<ManagerDashboard>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ManagerDashboard],
      providers: [provideRouter(routes)],
    }).compileComponents();

    fixture = TestBed.createComponent(ManagerDashboard);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('navigates to Pending Claims from the sidebar', async () => {
    const pendingClaimsLink = fixture.nativeElement.querySelector(
      'a[routerLink="/manager/pending-claims"]',
    ) as HTMLAnchorElement | null;

    expect(pendingClaimsLink?.getAttribute('href')).toBe('/manager/pending-claims');

    const router = TestBed.inject(Router);
    await router.navigateByUrl('/manager/pending-claims');
    expect(router.url).toBe('/manager/pending-claims');
  });
});
