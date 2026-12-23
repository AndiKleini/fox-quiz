import { Injectable, inject } from "@angular/core";
import { HttpClient, HttpErrorResponse, HttpParams } from "@angular/common/http";
import { catchError, concatMap, from, map, Observable, throwError } from "rxjs";
import { SessionFile } from "../entities/sessionfile";
import { SessionImportError } from "../entities/sessionimporterror";
import { SessionListItem } from "../entities/sessionlistitem";
import { SessionPage } from "../entities/sessionpage";
import { environment } from "../../environments/environment";

const apiBaseUrl = environment.apiBaseUrl;

/**
 * Reads the list of all sessions (REQ_7) and imports session files (REQ_11). Trainer facing: a list of all sessions is a list
 * of all quiz links and must not be reachable by a quizzer (REQ_8).
 */
@Injectable({ providedIn: 'root' })
export class SessionCatalogueService {
    private http = inject(HttpClient);

    /**
     * One slice of the session list, ordered by label. The search term filters over all
     * sessions rather than over the slices loaded so far, so the figures of the answer
     * refer to the matching sessions.
     */
    getSessions(search: string, page: number, size?: number): Observable<SessionPage> {
        let parameters = new HttpParams().set('page', page);
        if (search.trim().length > 0) {
            parameters = parameters.set('search', search);
        }
        if (size !== undefined) {
            parameters = parameters.set('size', size);
        }
        return this.http
            .get<SessionPageResponse>(`${apiBaseUrl}/session`, { params: parameters })
            .pipe(map(r => new SessionPage(
                r.page, r.size, r.totalElements, r.last, toSessionListItems(r.content))));
    }

    /**
     * The one session a trainer is about to hand to the quizzers (REQ_9). The same
     * representation as an entry of the list.
     */
    getSession(publicId: string): Observable<SessionListItem> {
        return this.http
            .get<SessionListItemResponse>(`${apiBaseUrl}/session/${publicId}`)
            .pipe(map(toSessionListItem));
    }

    /**
     * Imports the sessions of a file (REQ_11) and returns them. Only whether the file is JSON is
     * checked here, all other rules are up to the API. Fails with a {@link SessionImportError}.
     */
    importSessions(file: Blob): Observable<SessionListItem[]> {
        return from(file.text()).pipe(
            catchError(() => throwError(() => new SessionImportError('invalid', []))),
            map(text => SessionFile.parse(text)),
            concatMap(sessionFile => this.http
                .post<SessionListItemResponse[]>(`${apiBaseUrl}/session`, sessionFile.content)
                .pipe(
                    map(toSessionListItems),
                    catchError((error: HttpErrorResponse) =>
                        throwError(() => toImportError(error, sessionFile))))));
    }
}

interface SessionPageResponse {
    page: number;
    size: number;
    totalElements: number;
    last: boolean;
    content?: SessionListItemResponse[];
}

interface SessionImportErrorResponse {
    violations?: { location: string; rule: string }[];
}

interface SessionListItemResponse {
    publicId: string;
    name: string;
    questionCount: number;
}

function toSessionListItems(sessions: SessionListItemResponse[] | undefined): SessionListItem[] {
    return (sessions ?? []).map(toSessionListItem);
}

function toSessionListItem(session: SessionListItemResponse): SessionListItem {
    return new SessionListItem(session.publicId, session.name, session.questionCount);
}

function toImportError(error: HttpErrorResponse, sessionFile: SessionFile): SessionImportError {
    const violations = ((error.error as SessionImportErrorResponse | null)?.violations ?? [])
        .map(violation => ({ line: sessionFile.lineOf(violation.location), ...violation }))
        .sort((first, second) => first.line - second.line);
    switch (error.status) {
        case 400: return new SessionImportError('invalid', violations);
        case 409: return new SessionImportError('name-conflict', violations);
        default: return new SessionImportError('incomplete', []);
    }
}
