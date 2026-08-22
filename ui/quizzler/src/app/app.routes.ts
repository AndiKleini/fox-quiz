import { Routes } from '@angular/router';
import { QuizSessionComponent } from './quiz-session/quiz-session.component';
import { QuizAttemptStepComponent } from './quiz-attempt-step/quiz-attempt-step.component';
import { ErrorComponent } from './error/error.component';
import { QuizAttemptStepFinalComponent } from './quiz-attempt-step-final/quiz-attempt-step-final.component';
import { HarnessDecisionButtonComponent } from './harness-decision-button/harness-decision-button.component';
import { HarnessDecisionComponent } from './harness-decision/harness-decision.component';
import { HarnessSinglepickComponent } from './harness-singlepick/harness-singlepick.component';
import { HarnessMultipickComponent } from './harness-multipick/harness-multipick.component';
import { SessionDashboardComponent } from './session-dashboard/session-dashboard.component';
import { HarnessSessionDashboardComponent } from './harness-session-dashboard/harness-session-dashboard.component';

export const routes: Routes = [
    { path: 'quiz-session/:sessionId', component: QuizSessionComponent },
    { path: 'quiz-session/:sessionId/attempt/:attemptId', component: QuizAttemptStepFinalComponent },
    { path: 'quiz-session/:sessionId/attempt/:attemptId/question/:questionId', component: QuizAttemptStepComponent },
    { path: 'dashboard/:sessionId', component: SessionDashboardComponent },
    { path: 'error', component: ErrorComponent },
    { path: '', redirectTo: 'error', pathMatch: 'full' },
    { path: 'harness/decision-button', component: HarnessDecisionButtonComponent },
    { path: 'harness/decision', component: HarnessDecisionComponent },
    { path: 'harness/singlepick', component: HarnessSinglepickComponent },
    { path: 'harness/multipick', component: HarnessMultipickComponent },
    { path: 'harness/dashboard', component: HarnessSessionDashboardComponent }
];
