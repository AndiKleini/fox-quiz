import { Injectable, inject } from "@angular/core";
import { HttpClient, HttpParams } from "@angular/common/http";
import { map, Observable } from "rxjs";
import { SessionListItem } from "../entities/sessionlistitem";
import { SessionPage } from "../entities/sessionpage";
import { environment } from "../../environments/environment";

const apiBaseUrl = environment.apiBaseUrl;

/**
 * Reads the list of all sessions (REQ_7). Trainer facing: a list of all sessions is a list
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
     * The one session a trainer is about to hand to the quizzers (REQ_9). A sub-resource of
     * the session rather than the quizzer's session endpoint, which carries no name.
     */
    getSession(publicId: string): Observable<SessionListItem> {
        return this.http
            .get<SessionListItemResponse>(`${apiBaseUrl}/session/${publicId}/invitation`)
            .pipe(map(session => new SessionListItem(
                session.publicId, session.name ?? undefined, session.questionCount)));
    }
}

interface SessionPageResponse {
    page: number;
    size: number;
    totalElements: number;
    last: boolean;
    content?: SessionListItemResponse[];
}

interface SessionListItemResponse {
    publicId: string;
    name?: string;
    questionCount: number;
}

function toSessionListItems(sessions: SessionListItemResponse[] | undefined): SessionListItem[] {
    return (sessions ?? []).map(session => new SessionListItem(
        session.publicId, session.name ?? undefined, session.questionCount));
}
