import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { catchError, map, of } from 'rxjs';
import { AuthService } from './auth.service';

export const authGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (auth.user()) return true;
  return auth.bootstrap().pipe(
    map(() => true),
    catchError(() => of(router.createUrlTree(['/login'])))
  );
};

export const guestGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  const destination = () => {
    const workspace = auth.currentWorkspace();
    return router.createUrlTree([workspace?.onboardingCompleted === false ? '/onboarding' : '/app/dashboard']);
  };
  if (auth.user()) return destination();
  return auth.bootstrap().pipe(
    map(() => destination()),
    catchError(() => of(true))
  );
};

export const onboardedGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  const allow = () => {
    const workspace = auth.currentWorkspace();
    return workspace?.onboardingCompleted ? true : router.createUrlTree(['/onboarding']);
  };
  if (auth.user()) return allow();
  return auth.bootstrap().pipe(
    map(() => allow()),
    catchError(() => of(router.createUrlTree(['/login'])))
  );
};
