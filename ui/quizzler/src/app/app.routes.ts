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
import { SessionCatalogueComponent } from './session-catalogue/session-catalogue.component';
import { HarnessSessionCatalogueComponent } from './harness-session-catalogue/harness-session-catalogue.component';
import { SessionStartInviteComponent } from './session-start-invite/session-start-invite.component';
import { HarnessSessionStartInviteComponent } from './harness-session-start-invite/harness-session-start-invite.component';
import { TrainerAccessRequiredComponent } from './trainer-access-required/trainer-access-required.component';
import { trainerAccessGuard } from './trainer-access/trainer-access.guard';

export const routes: Routes = [
    { path: 'quiz-session/:sessionId', component: QuizSessionComponent },
    { path: 'quiz-session/:sessionId/attempt/:attemptId', component: QuizAttemptStepFinalComponent },
    { path: 'quiz-session/:sessionId/attempt/:attemptId/question/:questionId', component: QuizAttemptStepComponent },
    { path: 'session-catalogue', component: SessionCatalogueComponent, canActivate: [trainerAccessGuard] },
    { path: 'session-start-invite/:sessionId', component: SessionStartInviteComponent, canActivate: [trainerAccessGuard] },
    { path: 'dashboard/:sessionId', component: SessionDashboardComponent, canActivate: [trainerAccessGuard] },
    { path: 'trainer-access-required', component: TrainerAccessRequiredComponent },
    { path: 'error', component: ErrorComponent },
    { path: '', redirectTo: 'error', pathMatch: 'full' },
    { path: 'harness/decision-button', component: HarnessDecisionButtonComponent },
    { path: 'harness/decision', component: HarnessDecisionComponent },
    { path: 'harness/singlepick', component: HarnessSinglepickComponent },
    { path: 'harness/multipick', component: HarnessMultipickComponent },
    { path: 'harness/dashboard', component: HarnessSessionDashboardComponent },
    // the catalogue harness links its statistics action here, so the path stays walkable
    { path: 'harness/dashboard/:sessionId', component: HarnessSessionDashboardComponent },
    { path: 'harness/session-catalogue', component: HarnessSessionCatalogueComponent },
    { path: 'harness/session-start-invite', component: HarnessSessionStartInviteComponent },
    // the catalogue harness links its invite action here, so the path stays walkable
    { path: 'harness/session-start-invite/:sessionId', component: HarnessSessionStartInviteComponent }
];
