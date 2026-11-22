import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';

const WORKSPACE_KEY = 'fcrm.workspace';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const router = inject(Router);
  const headers: Record<string, string> = { 'X-FounderCRM': '1' };
  const workspaceId = sessionStorage.getItem(WORKSPACE_KEY);
  if (workspaceId) headers['X-Workspace-Id'] = workspaceId;
  return next(req.clone({ withCredentials: true, setHeaders: headers })).pipe(
    catchError(error => {
      const signingIn = req.url.includes('/api/auth/login')
        || req.url.includes('/api/auth/register')
        || req.url.includes('/api/auth/demo')
        || req.url.includes('/api/auth/me');
      if (error.status === 401 && !signingIn) {
        router.navigateByUrl('/login');
      }
      return throwError(() => error);
    })
  );
};
