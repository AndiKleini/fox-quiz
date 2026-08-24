import { Component, inject, signal } from '@angular/core';
import { Observable, of } from 'rxjs';
import { SessionStartInviteComponent } from '../session-start-invite/session-start-invite.component';
import { SessionCatalogueService } from '../services/session-catalogueservice';
import { SessionListItem } from '../entities/sessionlistitem';

/** Scenarios the harness can put the invitation into. */
type Scenario = 'named' | 'unnamed' | 'without-questions';

/** Serves one generated session instead of the API, so the page works without a backend. */
class StubSessionCatalogueService {

  public scenario: Scenario = 'named';

  getSession(publicId: string): Observable<SessionListItem> {
    switch (this.scenario) {
      case 'unnamed':
        return of(new SessionListItem(publicId, undefined, 45));
      case 'without-questions':
        return of(new SessionListItem(publicId, 'Noch leere Session', 0));
      default:
        return of(new SessionListItem(publicId, 'iSAQB Pool', 45));
    }
  }
}

@Component({
  selector: 'quizzler-harness-session-start-invite',
  standalone: true,
  imports: [SessionStartInviteComponent],
  templateUrl: './harness-session-start-invite.component.html',
  styleUrl: './harness-session-start-invite.component.css',
  providers: [{ provide: SessionCatalogueService, useClass: StubSessionCatalogueService }]
})
export class HarnessSessionStartInviteComponent {

  /** The stub the invitation below is talking to - the harness owns its scenario. */
  private stub = inject(SessionCatalogueService) as unknown as StubSessionCatalogueService;

  public scenario = signal<Scenario>('named');

  /**
   * Switching the scenario re-mounts the invitation, because it loads its session once on
   * initialisation - exactly as it does when the trainer opens the page.
   */
  public showScenario(scenario: Scenario): void {
    this.stub.scenario = scenario;
    this.scenario.set(scenario);
  }
}
