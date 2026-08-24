import { Component, inject, signal } from '@angular/core';
import { Observable, of } from 'rxjs';
import { SessionCatalogueComponent } from '../session-catalogue/session-catalogue.component';
import { SessionCatalogueService } from '../services/session-catalogueservice';
import { SessionListItem } from '../entities/sessionlistitem';
import { SessionPage } from '../entities/sessionpage';

/** Scenarios the harness can put the session list into. */
type Scenario = 'filled' | 'empty';

const SESSION_COUNT = 47;
const PAGE_SIZE = 20;

/**
 * Serves a generated session list instead of the API - including the search and the paging,
 * so that both can be exercised without a backend. The stub applies the same rules the API
 * does: all words of the term have to match, anywhere in name or public id, irrespective of
 * case, and the figures refer to the matching sessions.
 */
class StubSessionCatalogueService {

  public scenario: Scenario = 'filled';

  getSessions(search: string, page: number): Observable<SessionPage> {
    const matching = generatedSessions(this.scenario).filter(session => matches(session, search));
    const from = page * PAGE_SIZE;
    const content = matching.slice(from, from + PAGE_SIZE);
    return of(new SessionPage(
      page, PAGE_SIZE, matching.length, from + PAGE_SIZE >= matching.length, content));
  }
}

@Component({
  selector: 'quizzler-harness-session-catalogue',
  standalone: true,
  imports: [SessionCatalogueComponent],
  templateUrl: './harness-session-catalogue.component.html',
  styleUrl: './harness-session-catalogue.component.css',
  providers: [{ provide: SessionCatalogueService, useClass: StubSessionCatalogueService }]
})
export class HarnessSessionCatalogueComponent {

  /** The stub the list below is talking to - the harness owns its scenario. */
  private stub = inject(SessionCatalogueService) as unknown as StubSessionCatalogueService;

  public scenario = signal<Scenario>('filled');

  public sessionCount = SESSION_COUNT;
  public pageSize = PAGE_SIZE;

  /** The statistics link leads to the dashboard harness, so the whole path is walkable. */
  public statisticsRoute = '/harness/dashboard';

  /** The invitation link leads to the invitation harness, for the same reason. */
  public inviteRoute = '/harness/session-start-invite';

  /**
   * Switching the scenario re-mounts the list, because it loads its first slice once on
   * initialisation - exactly as it does when the trainer opens the page.
   */
  public showScenario(scenario: Scenario): void {
    this.stub.scenario = scenario;
    this.scenario.set(scenario);
  }
}

/**
 * A deterministic set of sessions covering what the list has to survive: named and nameless
 * ones, two sharing a label, and enough of them to scroll through several slices.
 */
function generatedSessions(scenario: Scenario): SessionListItem[] {
  if (scenario === 'empty') {
    return [];
  }
  const sessions: SessionListItem[] = [
    new SessionListItem('isaqb-pool', 'iSAQB Pool', 45),
    new SessionListItem('isaqb-all', 'iSAQB Alle Fragen', 38),
    new SessionListItem('session-part-1-2', 'Workshop Teil 1 und 2', 5),
    // no name: the list falls back to the public id as label
    new SessionListItem('11111111-2222-3333-4444-555555555555', undefined, 4),
    // same label twice: the order is completed by the public id
    new SessionListItem('doppelt-a', 'Doppelter Name', 6),
    new SessionListItem('doppelt-b', 'Doppelter Name', 7)
  ];
  for (let index = sessions.length; index < SESSION_COUNT; index++) {
    sessions.push(new SessionListItem(`workshop-${index}`, `Workshop ${index}`, (index % 9) + 3));
  }
  return sessions.sort(byLabelThenPublicId);
}

/** The order of the list: by label, case-insensitively, completed by the unique public id. */
function byLabelThenPublicId(first: SessionListItem, second: SessionListItem): number {
  const byLabel = first.label.toLocaleLowerCase().localeCompare(second.label.toLocaleLowerCase());
  return byLabel !== 0 ? byLabel : first.publicId.localeCompare(second.publicId);
}

/** All words of the term have to appear in the name or in the public id. */
function matches(session: SessionListItem, search: string): boolean {
  const words = search.trim().toLocaleLowerCase().split(/\s+/).filter(word => word.length > 0);
  const searchable = `${session.name ?? ''} ${session.publicId}`.toLocaleLowerCase();
  return words.every(word => searchable.includes(word));
}
