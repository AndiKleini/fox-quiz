import { Injectable, inject } from "@angular/core";
import { HttpClient } from "@angular/common/http";
import { map, Observable } from "rxjs";
import { QuizAttempt } from "../entities/quizattempt";
import { Answer } from "../entities/answer";
import { environment } from "../../environments/environment";

const apiBaseUrl = environment.apiBaseUrl;

@Injectable({ providedIn: 'root' })
export class QuizAttemptService {
    private http = inject(HttpClient);

    createAttempt(sessionId: string): Observable<QuizAttempt> {
        return this.http.post<QuizAttempt>(`${apiBaseUrl}/session/${sessionId}/attempt`, null).pipe(
            map(r => new QuizAttempt(r.attemptId, r.sessionId, r.completed, r.questionIds ?? []))
        );
    }

    getAttempt(sessionId: string, attemptId: string): Observable<QuizAttempt> {
        return this.http.get<QuizAttempt>(`${apiBaseUrl}/session/${sessionId}/attempt/${attemptId}`).pipe(
            map(r => new QuizAttempt(r.attemptId, r.sessionId, r.completed, r.questionIds ?? []))
        );
    }

    submitAnswer(sessionId: string, attemptId: string, questionId: number, selectedOptionIds: number[]): Observable<Answer> {
        return this.http.post<AnswerResponse>(
            `${apiBaseUrl}/session/${sessionId}/attempt/${attemptId}/answer`,
            { questionId, selectedOptionIds, selectedOptionId: selectedOptionIds[0] /* TODO: Remove once API supports multi pick answers */ }
        ).pipe(
            map(r => new Answer(
                r.id,
                r.attemptId,
                r.questionId,
                toOptionIds(r.selectedOptionIds, r.selectedOptionId),
                toOptionIds(r.correctOptionIds, r.correctOptionId),
                r.submittedAt))
        );
    }
}

/**
 * Wire format of an answer.
 *
 * BRIDGE: the scalar `selectedOptionId` / `correctOptionId` fields are the single pick era
 * API shape. They are sent and read alongside the id lists so that the client keeps working
 * against an API that does not support multi pick answers yet. To be removed - here and in
 * the request payload above - once the API delivers the id lists.
 */
interface AnswerResponse {
    id: number;
    attemptId: string;
    questionId: number;
    selectedOptionIds?: number[];
    correctOptionIds?: number[];
    selectedOptionId?: number;
    correctOptionId?: number;
    submittedAt: string;
}

function toOptionIds(optionIds: number[] | undefined, legacyOptionId: number | undefined): number[] {
    if (optionIds) {
        return optionIds;
    }
    return legacyOptionId === undefined ? [] : [legacyOptionId];
}
