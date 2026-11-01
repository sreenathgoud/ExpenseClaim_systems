import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { AdminDashboard } from './admin-dashboard';
import { routes } from '../../app.routes';

describe('AdminDashboard', () => {
  let component: AdminDashboard;
  let fixture: ComponentFixture<AdminDashboard>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AdminDashboard],
      providers: [provideRouter(routes)],
    }).compileComponents();

    fixture = TestBed.createComponent(AdminDashboard);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('navigates to the Departments page from the sidebar', async () => {
    const departmentsLink = fixture.nativeElement.querySelector(
      'a[routerLink="/admin/departments"]',
    ) as HTMLAnchorElement | null;

    expect(departmentsLink?.getAttribute('href')).toBe('/admin/departments');

    const router = TestBed.inject(Router);
    await router.navigateByUrl('/admin/departments');
    expect(router.url).toBe('/admin/departments');
  });
});
