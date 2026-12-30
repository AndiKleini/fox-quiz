import { Injectable, inject } from "@angular/core";
import { HttpClient, HttpErrorResponse } from "@angular/common/http";
import { catchError, map, Observable, of, throwError } from "rxjs";
import { environment } from "../../environments/environment";

export const TRAINER_ACCESS_URL = `${environment.apiBaseUrl}/trainer-access`;

/**
 * Asks the API whether the caller has trainer access (REQ_8). The UI cannot decide this itself:
 * it cannot read the trainer cookie and does not know whether the access control is active.
 */
@Injectable({ providedIn: 'root' })
export class TrainerAccessService {
    private http = inject(HttpClient);

    /** Fails if the API gives no answer, so that an outage is not mistaken for missing access. */
    hasAccess(): Observable<boolean> {
        return this.http.get<void>(TRAINER_ACCESS_URL).pipe(
            map(() => true),
            catchError((error: HttpErrorResponse) =>
                error.status === 401 ? of(false) : throwError(() => error)));
    }
}
