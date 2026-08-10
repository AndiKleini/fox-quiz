import { Injectable, inject } from "@angular/core";
import { HttpClient } from "@angular/common/http";
import { Observable } from "rxjs";
import { SinglePickQuestion } from "../entities/singlepickquestion";
import { MultiPickQuestion } from "../entities/multipickquestion";
import { DecisionQuestion } from "../entities/decisionquestion";
import { SinglePickResult } from "../entities/singlepickresult";
import { environment } from "../../environments/environment";

const apiBaseUrl = environment.apiBaseUrl;

@Injectable({  providedIn: 'root'})
export class QuestionService {
    private http = inject(HttpClient);

    getSinglePickQuestionById(id: number): Observable<SinglePickQuestion> {
      return this.http.get<SinglePickQuestion>(`${apiBaseUrl}/question/${id}`);
    }

    getMultiPickQuestionById(id: number): Observable<MultiPickQuestion> {
      return this.http.get<MultiPickQuestion>(`${apiBaseUrl}/question/${id}`);
    }

    getDecisionQuestionById(id: number): Observable<DecisionQuestion> {
      return this.http.get<DecisionQuestion>(`${apiBaseUrl}/question/${id}`);
    }
    // method is currently stubbed out only
    // eslint-disable-next-line
    evaluate(question: SinglePickQuestion, selectedOptionId: number) : SinglePickResult {
      return new SinglePickResult(2);
    }
}
