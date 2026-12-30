import { inject } from '@angular/core';
import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { Router } from '@angular/router';
import { catchError, EMPTY, throwError } from 'rxjs';
import { TRAINER_ACCESS_URL } from '../services/trainer-accessservice';
import { environment } from '../../environments/environment';

/**
 * Lets the browser send the trainer cookie to the API, and shows the page about missing access
 * when an already opened trainer view loses it, e.g. because the secret was changed (REQ_8).
 */
export const trainerAccessInterceptor: HttpInterceptorFn = (request, next) => {
  if (!request.url.startsWith(environment.apiBaseUrl)) {
    return next(request);
  }
  const router = inject(Router);

  return next(request.clone({ withCredentials: true })).pipe(
    catchError((error: HttpErrorResponse) => {
      // the routing guard handles the answer to its own question
      if (error.status !== 401 || request.url === TRAINER_ACCESS_URL) {
        return throwError(() => error);
      }
      // the address of the view is kept, so that a reload opens it again
      router.navigateByUrl('/trainer-access-required', { skipLocationChange: true });
      // completes without an error, or the view would navigate to the error page
      return EMPTY;
    }));
};
