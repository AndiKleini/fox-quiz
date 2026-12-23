import { Component, DestroyRef, ElementRef, OnDestroy, OnInit, computed, effect, inject, input, signal, viewChild } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, debounceTime, filter, Observable, of } from 'rxjs';
import { SessionImportError } from '../entities/sessionimporterror';
import { SessionListItem } from '../entities/sessionlistitem';
import { SessionCatalogueService } from '../services/session-catalogueservice';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';

/**
 * The trainer's list of all sessions (REQ_7) - the page from which a session's statistics
 * are reached.
 *
 * The list is loaded slice by slice while the trainer scrolls, the same way the dashboard
 * loads its questions. Two rules of the requirement shape the code here:
 *
 * - the search filters over all sessions, so a term is part of the request rather than a
 *   filter over what has been loaded; changing it restarts the list at the first slice;
 * - a slice that arrives for a term the trainer has meanwhile changed is discarded, so a
 *   slow answer for an earlier term can never appear under a later one.
 *
 * The trainer can also import a session file here (REQ_11). The list is restarted afterwards.
 *
 * The page discloses every quiz link; it must not be reachable by a
 * quizzer (REQ_8).
 */
@Component({
  selector: 'quizzler-session-catalogue',
  standalone: true,
  imports: [],
  templateUrl: './session-catalogue.component.html',
  styleUrl: './session-catalogue.component.css'
})
export class SessionCatalogueComponent implements OnInit, OnDestroy {

  private router = inject(Router);
  private catalogueService = inject(SessionCatalogueService);

  private sentinel = viewChild<ElementRef<HTMLElement>>('sentinel');
  private observer?: IntersectionObserver;
  private nextPage = 0;
  /** The term of the most recent request. */
  private requestedTerm = '';
  /** Counts the requests - a slice answering any but the most recent one is stale. */
  private requestCount = 0;
  private destroyRef = inject(DestroyRef);
  private searchTerm$: Observable<string>;

  /**
   * Where the statistics link of an entry points. A route rather than a fixed path so that
   * the harness can send it to the dashboard harness instead of the real dashboard.
   */
  public statisticsRoute = input('/dashboard');

  /** Where the invitation link of an entry points - the publish view of REQ_9. */
  public inviteRoute = input('/session-start-invite');

  public sessions = signal<SessionListItem[]>([]);
  public searchTerm = signal('');
  /** The term the currently shown result belongs to - what an empty result has to name. */
  public shownTerm = signal('');
  public isLoading = signal(true);
  public isLoadingMore = signal(false);
  /** Whether the last slice of the list has been loaded. */
  public isListComplete = signal(false);

  public isImporting = signal(false);
  /** The names of the sessions imported last, until the next import is started. */
  public importedNames = signal<string[]>([]);
  public importError = signal<SessionImportError | undefined>(undefined);

  /** Nothing matches the term the trainer entered - distinct from a database without sessions. */
  public isWithoutMatch = computed(() =>
    !this.isLoading() && this.sessions().length === 0 && this.shownTerm().trim().length > 0);

  /** No session exists at all - the trainer has not created one yet. */
  public isWithoutSessions = computed(() =>
    !this.isLoading() && this.sessions().length === 0 && this.shownTerm().trim().length === 0);

  constructor() {
    effect(() => this.observeSentinel(this.sentinel()?.nativeElement));
    this.searchTerm$ = toObservable(this.searchTerm).pipe(
        debounceTime(300),
        filter(term => term !== this.requestedTerm), 
        // only proceed if the new search term is distinct from the previous one
        takeUntilDestroyed(this.destroyRef));
    this.searchTerm$.subscribe((searchText) => this.search(searchText));
  }

  ngOnInit(): void {
    this.loadNextSessions();
  }

  ngOnDestroy(): void {
    this.observer?.disconnect();
  }

  /**
   * Restarts the list for a new search term. The loaded entries are dropped rather than
   * filtered, because the term is answered by the API over all sessions.
   */
  public search(term: string): void {
    this.sessions.set([]);
    this.isListComplete.set(false);
    this.isLoading.set(true);
    this.nextPage = 0;
    // deliberately not through loadNextSessions: a new term must restart the list even while
    // a slice for the previous one is still on its way, or typing on would be swallowed
    this.request(term, 0);
  }

  /**
   * Appends the next slice. Guarded against the sentinel firing again while a slice is
   * still on its way, and against loading past the end of the list.
   */
  public loadNextSessions(): void {
    if (this.isLoadingMore() || this.isListComplete()) {
      return;
    }
    this.request(this.requestedTerm, this.nextPage);
  }

  private request(term: string, page: number): void {
    this.requestedTerm = term;
    const requestNumber = ++this.requestCount;
    this.isLoadingMore.set(true);

    this.catalogueService.getSessions(term, page)
      .pipe(
        catchError(error => this.toErrorPage(error)),
        takeUntilDestroyed(this.destroyRef))
      .subscribe(loaded => {
        if (!loaded || requestNumber !== this.requestCount) {
          // the list has been restarted, by typing on or by an import - this slice is outdated.
          // The loading guard stays set: the most recent request is still running.
          return;
        }
        this.isLoadingMore.set(false);
        this.isLoading.set(false);
        this.shownTerm.set(term);
        this.sessions.update(shown => [...shown, ...loaded.content]);
        this.isListComplete.set(loaded.last);
        this.nextPage++;
        this.rearmSentinel(loaded.content.length);
      });
  }

  /** Imports the file the trainer has chosen. The input is reset, so that the same file can be chosen again. */
  public onFileChosen(input: HTMLInputElement): void {
    const file = input.files?.[0];
    input.value = '';
    if (file) {
      this.importFile(file);
    }
  }

  private importFile(file: File): void {
    this.isImporting.set(true);
    this.importedNames.set([]);
    this.importError.set(undefined);

    this.catalogueService.importSessions(file)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: imported => {
          this.isImporting.set(false);
          this.importedNames.set(imported.map(session => session.name));
          this.search(this.searchTerm());
        },
        error: (error: SessionImportError) => {
          this.isImporting.set(false);
          this.importError.set(error);
          if (error.reason === 'incomplete') {
            // some of the sessions may have been stored before the import failed
            this.search(this.searchTerm());
          }
        }
      });
  }

  /** The address of a session's statistics - by public id, never by name. */
  public statisticsLinkOf(session: SessionListItem): string {
    return `${this.statisticsRoute()}/${session.publicId}`;
  }

  public openStatistics(session: SessionListItem): void {
    this.router.navigateByUrl(this.statisticsLinkOf(session));
  }

  /** The address of the session's invitation - by public id, never by name. */
  public inviteLinkOf(session: SessionListItem): string {
    return `${this.inviteRoute()}/${session.publicId}`;
  }

  public openInvite(session: SessionListItem): void {
    this.router.navigateByUrl(this.inviteLinkOf(session));
  }

  /**
   * Continues the loading while the sentinel is still in view.
   *
   * The observer is edge triggered: it reports a change of the intersection state, not that
   * the element is visible. A slice that does not push the sentinel out of the viewport -
   * a short slice, a tall screen, a narrow search result - therefore produces no further
   * event, and the list would stop growing until the trainer happens to scroll. Observing
   * the element anew re-delivers its current state and so continues the loading.
   *
   * An empty slice stops it: without that guard a backend answering "not the last page" with
   * no content would be asked for the next page forever.
   */
  private rearmSentinel(loadedCount: number): void {
    if (loadedCount === 0 || this.isListComplete()) {
      return;
    }
    this.observeSentinel(this.sentinel()?.nativeElement);
  }

  /**
   * Watches the sentinel below the last loaded entry. It is absent once the list is
   * complete, and absent without an IntersectionObserver - the list then simply stops
   * growing instead of failing.
   */
  private observeSentinel(element: HTMLElement | undefined): void {
    this.observer?.disconnect();
    if (!element || typeof IntersectionObserver === 'undefined') {
      return;
    }
    this.observer = new IntersectionObserver(
      entries => {
        if (entries.some(entry => entry.isIntersecting)) {
          this.loadNextSessions();
        }
      });
    this.observer.observe(element);
  }

  private toErrorPage(error: unknown) {
    console.error((error as { message?: string })?.message ?? error);
    this.isLoading.set(false);
    this.isLoadingMore.set(false);
    this.router.navigate(['/error']);
    return of(undefined);
  }
}
