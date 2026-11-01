import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { App } from './app';
import { routes } from './app.routes';

describe('App', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter(routes)],
    })
      .compileComponents();
  });

  it('should create the app and display the existing login page at the root URL', async () => {
    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();
    const router = TestBed.inject(Router);
    await router.navigateByUrl('/');
    fixture.detectChanges();
    await fixture.whenStable();
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('app-login')).toBeTruthy();
    expect(compiled.textContent).toContain('Welcome Back!');
  });

  it('keeps existing Employee, Admin, Manager, and Finance dashboard routes navigable', async () => {
    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();
    await fixture.whenStable();
    const router = TestBed.inject(Router);

    for (const path of [
      '/employee-dashboard',
      '/admin-dashboard',
      '/manager-dashboard',
      '/finance-dashboard',
    ]) {
      await router.navigateByUrl(path);
      fixture.detectChanges();
      await fixture.whenStable();
      expect(router.url).toBe(path);
      expect((fixture.nativeElement as HTMLElement).textContent?.trim().length).toBeGreaterThan(0);
    }
  });

  it('redirects unknown URLs to the existing starting page', async () => {
    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();
    await fixture.whenStable();
    const router = TestBed.inject(Router);

    await router.navigateByUrl('/not-a-real-page');
    fixture.detectChanges();
    await fixture.whenStable();

    expect(router.url).toBe('/');
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Welcome Back!');
  });
});
