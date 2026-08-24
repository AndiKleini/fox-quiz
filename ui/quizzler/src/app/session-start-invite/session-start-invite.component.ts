import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { catchError, of } from 'rxjs';
import { DomSanitizer, SafeHtml } from '@angular/platform-browser';
import { toString as toQrCode } from 'qrcode';
import { SessionListItem } from '../entities/sessionlistitem';
import { SessionCatalogueService } from '../services/session-catalogueservice';

/**
 * Hands one session to the quizzers (REQ_9): the address of its start page as a QR code to
 * scan, and the same address as text to copy or to read out.
 *
 * The page is opened by a trainer but shown to the room - it ends up on a beamer in front of
 * every attendee. It therefore displays nothing but this session and its link: no other
 * session, no figure of the dashboard, no question and no solution.
 *
 * Publishing is a display, not a state: the page writes nothing, and the link is valid
 * whether or not it was ever opened.
 */
@Component({
  selector: 'quizzler-session-start-invite',
  standalone: true,
  imports: [],
  templateUrl: './session-start-invite.component.html',
  styleUrl: './session-start-invite.component.css'
})
export class SessionStartInviteComponent implements OnInit {

  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private catalogueService = inject(SessionCatalogueService);
  private sanitizer = inject(DomSanitizer);
  private sessionId = this.route.snapshot.paramMap.get('sessionId') ?? '';

  public session = signal<SessionListItem | undefined>(undefined);
  public isLoading = signal(true);
  /** The QR code as inline SVG - it scales to the projector without turning blurry. */
  public qrCode = signal<SafeHtml | undefined>(undefined);
  public copyState = signal<'idle' | 'copied' | 'unavailable'>('idle');

  /**
   * The absolute address of the session's start page. Absolute because a phone scanning the
   * code has no context to resolve a relative address against - and taken from the origin
   * this page is served from, which makes the deployment responsible for serving the ui
   * under an address the attendees can reach.
   */
  public startUrl = computed(() => `${window.location.origin}/quiz-session/${this.sessionId}`);

  /** What the trainer sees on the projector: the name, or the public id when there is none. */
  public label = computed(() => this.session()?.label ?? this.sessionId);

  /** An attempt for a session without questions is refused - the link would fail on scan. */
  public isWithoutQuestions = computed(() => this.session()?.questionCount === 0);

  ngOnInit(): void {
    this.renderQrCode();
    this.catalogueService.getSession(this.sessionId)
      .pipe(catchError(error => this.toErrorPage(error)))
      .subscribe(session => {
        this.isLoading.set(false);
        if (session) {
          this.session.set(session);
        }
      });
  }

  /**
   * Copies the link so the trainer can paste it into a chat or a mail. The clipboard exists
   * only in a secure context, so a deployment reached over plain http has none - the page
   * then says so instead of appearing to have done nothing, and the link stays selectable.
   */
  public copyLink(): void {
    const clipboard = navigator.clipboard;
    if (!clipboard) {
      this.copyState.set('unavailable');
      return;
    }
    clipboard.writeText(this.startUrl())
      .then(() => this.copyState.set('copied'))
      .catch(() => this.copyState.set('unavailable'));
  }

  public backToCatalogue(): void {
    this.router.navigate(['/session-catalogue']);
  }

  private renderQrCode(): void {
    toQrCode(this.startUrl(), { type: 'svg', errorCorrectionLevel: 'M', margin: 1 })
      .then(svg => this.qrCode.set(this.sanitizer.bypassSecurityTrustHtml(svg)))
      .catch(error => console.error((error as { message?: string })?.message ?? error));
  }

  private toErrorPage(error: unknown) {
    console.error((error as { message?: string })?.message ?? error);
    this.isLoading.set(false);
    this.router.navigate(['/error']);
    return of(undefined);
  }
}
