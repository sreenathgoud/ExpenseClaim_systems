import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { AuthenticationService } from '../auth/authentication.service';
import { routes } from '../app.routes';
import { ChangePassword } from './change-password';

describe('ChangePassword', () => {
  const changePassword = vi.fn(() => of(void 0));
  const getPasswordChangeErrorMessage = vi.fn(() => 'Current password is incorrect.');

  beforeEach(async () => {
    changePassword.mockReset();
    changePassword.mockReturnValue(of(void 0));
    getPasswordChangeErrorMessage.mockReset();
    getPasswordChangeErrorMessage.mockReturnValue('Current password is incorrect.');

    await TestBed.configureTestingModule({
      imports: [ChangePassword],
      providers: [
        provideRouter(routes),
        {
          provide: AuthenticationService,
          useValue: { changePassword, getPasswordChangeErrorMessage },
        },
      ],
    }).compileComponents();
  });

  it('updates the password and clears sensitive form fields on success', () => {
    const fixture = TestBed.createComponent(ChangePassword);
    const component = fixture.componentInstance;
    component.currentPassword = 'old-password';
    component.newPassword = 'new-password';
    component.confirmPassword = 'new-password';

    component.submitPasswordChange();

    expect(changePassword).toHaveBeenCalledWith({
      currentPassword: 'old-password',
      newPassword: 'new-password',
    });
    expect(component.currentPassword).toBe('');
    expect(component.newPassword).toBe('');
    expect(component.confirmPassword).toBe('');
    expect(component.successMessage).toBe('Your password has been changed.');
    expect(component.isSaving).toBe(false);
  });

  it('does not send a request when passwords do not match', () => {
    const fixture = TestBed.createComponent(ChangePassword);
    const component = fixture.componentInstance;
    component.currentPassword = 'old-password';
    component.newPassword = 'new-password';
    component.confirmPassword = 'different-password';

    component.submitPasswordChange();

    expect(changePassword).not.toHaveBeenCalled();
    expect(component.errorMessage).toBe('The new passwords do not match.');
  });

  it('requires a new password with at least eight characters', () => {
    const fixture = TestBed.createComponent(ChangePassword);
    const component = fixture.componentInstance;
    component.currentPassword = 'old-password';
    component.newPassword = 'short';
    component.confirmPassword = 'short';

    component.submitPasswordChange();

    expect(changePassword).not.toHaveBeenCalled();
    expect(component.errorMessage).toContain('at least 8 characters');
  });

  it('displays errors returned by the password API', () => {
    changePassword.mockReturnValue(throwError(() => new Error('bad password')));
    const fixture = TestBed.createComponent(ChangePassword);
    const component = fixture.componentInstance;
    component.currentPassword = 'wrong-password';
    component.newPassword = 'new-password';
    component.confirmPassword = 'new-password';

    component.submitPasswordChange();

    expect(getPasswordChangeErrorMessage).toHaveBeenCalled();
    expect(component.errorMessage).toBe('Current password is incorrect.');
    expect(component.isSaving).toBe(false);
  });
});
