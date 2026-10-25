import { Injectable, inject } from "@angular/core";
import { HttpClient } from "@angular/common/http";
import { map, Observable } from "rxjs";
import { SessionDashboard } from "../entities/sessiondashboard";
import { DashboardOption, DashboardQuestion } from "../entities/dashboardquestion";
import { DashboardQuestionPage } from "../entities/dashboardquestionpage";
import { QuestionType } from "../entities/questiontype";
import { environment } from "../../environments/environment";

const apiBaseUrl = environment.apiBaseUrl;

/**
 * Reads the statistics of a conducted session (REQ_5). Trainer facing: the responses
 * disclose the correct solution of every question, unlike the question endpoint used
 * during an attempt.
 */
@Injectable({ providedIn: 'root' })
export class SessionDashboardService {
    private http = inject(HttpClient);

    /** The attempt figures of the session. */
    getDashboard(sessionId: string): Observable<SessionDashboard> {
        return this.http.get<DashboardResponse>(`${apiBaseUrl}/session/${sessionId}/dashboard`).pipe(
            map(r => new SessionDashboard(r.sessionId, r.startedAttempts, r.finishedAttempts, r.questionCount))
        );
    }

    /** One slice of the question list, in the order of the session's question list. */
    getQuestions(sessionId: string, page: number, size?: number): Observable<DashboardQuestionPage> {
        const sizeParameter = size === undefined ? '' : `&size=${size}`;
        return this.http
            .get<QuestionPageResponse>(`${apiBaseUrl}/session/${sessionId}/dashboard/questions?page=${page}${sizeParameter}`)
            .pipe(map(r => new DashboardQuestionPage(
                r.page, r.size, r.totalElements, r.last, toDashboardQuestions(r.content))));
    }
}

interface DashboardResponse {
    sessionId: string;
    startedAttempts: number;
    finishedAttempts: number;
    questionCount: number;
}

interface QuestionPageResponse {
    page: number;
    size: number;
    totalElements: number;
    last: boolean;
    content?: DashboardQuestionResponse[];
}

interface DashboardQuestionResponse {
    questionId: number;
    position: number;
    title: string;
    text: string;
    type: QuestionType;
    answerCount: number;
    correctCount: number;
    incorrectCount: number;
    positiveCategory?: string;
    negativeCategory?: string;
    options?: DashboardOptionResponse[];
}

interface DashboardOptionResponse {
    optionId: number;
    text: string;
    correct: boolean;
    pickedCount: number;
}

function toDashboardQuestions(questions: DashboardQuestionResponse[] | undefined): DashboardQuestion[] {
    return (questions ?? []).map(question => new DashboardQuestion(
        question.questionId,
        question.position,
        question.title,
        question.text,
        question.type,
        question.answerCount,
        question.correctCount,
        question.incorrectCount,
        toDashboardOptions(question.options),
        question.positiveCategory ?? undefined,
        question.negativeCategory ?? undefined));
}

function toDashboardOptions(options: DashboardOptionResponse[] | undefined): DashboardOption[] {
    return (options ?? []).map(option => new DashboardOption(
        option.optionId, option.text, option.correct, option.pickedCount));
}
