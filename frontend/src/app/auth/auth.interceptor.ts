import { inject } from '@angular/core';
import { HttpInterceptorFn } from '@angular/common/http';
import { API_GATEWAY_BASE_URL, AuthenticationService } from './authentication.service';

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const authentication = inject(AuthenticationService);
  const isGatewayRequest = request.url.startsWith(`${API_GATEWAY_BASE_URL}/`);
  const isLoginRequest = request.url.startsWith(`${API_GATEWAY_BASE_URL}/api/auth/login`);
  const token = authentication.getAccessToken();

  if (!isGatewayRequest || isLoginRequest || !token) {
    return next(request);
  }

  return next(request.clone({ setHeaders: { Authorization: `Bearer ${token}` } }));
};
