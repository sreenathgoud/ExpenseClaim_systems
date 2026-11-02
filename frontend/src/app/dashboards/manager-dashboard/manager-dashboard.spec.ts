import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { ManagerDashboard } from './manager-dashboard';
import { routes } from '../../app.routes';
import { WorkflowApiService } from '../../services/workflow-api.service';

describe('ManagerDashboard', () => {
  let component: ManagerDashboard;
  let fixture: ComponentFixture<ManagerDashboard>;
  let getManagerClaims: ReturnType<typeof vi.fn>;

  beforeEach(async () => {
    getManagerClaims = vi.fn(() => of([]));
    await TestBed.configureTestingModule({
      imports: [ManagerDashboard],
      providers: [
        provideRouter(routes),
        {
          provide: WorkflowApiService,
          useValue: {
            getManagerClaims,
            getErrorMessage: () => 'Request failed',
          },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(ManagerDashboard);
    component = fixture.componentInstance;
    fixture.detectChanges();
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

  it('clears the session and routes to login from Logout', async () => {
    sessionStorage.setItem('expense-claim.access-token', 'test-token');
    sessionStorage.setItem('expense-claim.user-id', '1');
    const logoutLink = fixture.nativeElement.querySelector(
      '.sidebar-bottom a[routerLink="/"]',
    ) as HTMLAnchorElement | null;
    expect(logoutLink).toBeTruthy();

    logoutLink!.click();
    await fixture.whenStable();

    expect(sessionStorage.getItem('expense-claim.access-token')).toBeNull();
    expect(sessionStorage.getItem('expense-claim.user-id')).toBeNull();
    expect(TestBed.inject(Router).url).toBe('/');
  });

  it('explains how an administrator assigns the manager after a forbidden response', async () => {
    getManagerClaims.mockReturnValue(
      throwError(() => new HttpErrorResponse({ status: 403 })),
    );
    fixture = TestBed.createComponent(ManagerDashboard);
    component = fixture.componentInstance;
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(component.loadError).toContain('Admin Portal > Departments > View Details');
    expect(component.loadError).toContain('Pending Claims > View Claim Details > Approve Claim');
    expect(fixture.nativeElement.textContent).toContain('save the assignment');
  });
});
