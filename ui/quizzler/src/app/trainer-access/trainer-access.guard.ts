import { inject } from '@angular/core';
import { CanActivateFn, RedirectCommand, Router } from '@angular/router';
import { catchError, map, of } from 'rxjs';
import { TrainerAccessService } from '../services/trainer-accessservice';

/**
 * Opens a trainer view only with trainer access (REQ_8). This is a matter of usability, the
 * protection itself is up to the API.
 */
export const trainerAccessGuard: CanActivateFn = (_route, state) => {
  const router = inject(Router);

  return inject(TrainerAccessService).hasAccess().pipe(
    map(hasAccess => hasAccess || new RedirectCommand(
      router.parseUrl('/trainer-access-required'),
      // keeps the address of the requested view, so that a reload opens it once the cookie is set
      { browserUrl: state.url })),
    catchError(error => {
      console.error(error?.message ?? error);
      return of(router.parseUrl('/error'));
    }));
};
