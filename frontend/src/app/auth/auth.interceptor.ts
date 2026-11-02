import { inject } from '@angular/core';
import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { API_GATEWAY_BASE_URL, AuthenticationService } from './authentication.service';

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const authentication = inject(AuthenticationService);
  const router = inject(Router);
  const isGatewayRequest = request.url.startsWith(`${API_GATEWAY_BASE_URL}/api/`);
  const isLoginRequest = request.url === `${API_GATEWAY_BASE_URL}/api/auth/login`;
  const token = authentication.getAccessToken();

  if (!isGatewayRequest || isLoginRequest || !token) {
    return next(request);
  }

  return next(request.clone({ setHeaders: { Authorization: `Bearer ${token}` } })).pipe(
    catchError((error: unknown) => {
      if (
        error instanceof HttpErrorResponse &&
        error.status === 401 &&
        authentication.getAccessToken() !== null
      ) {
        authentication.clearSession();
        authentication.markSessionExpired();
        void router.navigateByUrl('/');
      }
      return throwError(() => error);
    }),
  );
};
