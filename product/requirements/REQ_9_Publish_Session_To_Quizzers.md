# REQ_9 Publish Session to Quizzers

A page that hands a session to the quizzers: it shows the link to the session's start page as a
QR code the attendees scan, and offers the same link for copying. It is the counterpart of the
session dashboard — the dashboard reads a session that was conducted, this page starts one.

The page is reached from the session list ([REQ_7](REQ_7_Find_And_Navigate_To_Statistics_Session.md)),
next to that entry's link to the statistics.

## What is published

* What the quizzers receive is the address of the **start page of the session** — the page from which an attempt is created ([REQ_1](REQ_1_Quiz_Journey.md)). It is addressed by the session's public id, the identifier that must stay stable because links are handed out from it.
* The link is **not** a secret and does not expire. Publishing is a display, not a state: it does not change the session, and there is no published or unpublished session. The same link works before, during and after the page has ever been opened.
* A session can be published repeatedly and by several trainers at the same time without interfering.

## Trainer facing, quizzer readable

The page is opened and operated by a trainer, so like the dashboard and the session list it
requires trainer authentication ([REQ_8](REQ_8_Trainer_Access_Control.md)). Unlike them it is
**shown to the room**: it ends up on a beamer or in a screen share in front of every attendee.

That makes it the one trainer view whose content is deliberately public, and it constrains what may
appear on it:

* Nothing but this one session and its link is displayed. No other session, no navigation that reveals the session list, no figure from the dashboard, and never a question or its solution.
* The session is identified on screen by its **name** (its public id when it has none, following the label rule of [REQ_7](REQ_7_Find_And_Navigate_To_Statistics_Session.md)), so that the trainer sees which session is being projected before the attendees scan it.

Behavior:

*Addressing*

* The page is addressed by the session's public id, so it can be opened from a link and survives a reload.
* Opening it for a session that does not exist leads to the same not-found handling the other session views apply; it does not show an empty QR code.
* Returning from the page leads back to the session list.

*The QR code*

* The page displays a QR code that encodes the **absolute** URL of the session's start page. Absolute, because a phone scanning it has no context to resolve a relative address against.
* The code is generated **in the browser** from that URL. No image is fetched from the API — nothing about publishing needs to be protected or transported, and the page keeps working while only the API is unreachable.
* The code is rendered large and in full contrast, so that it is scannable from the back of a training room when projected, and it stays square and undistorted when the window is resized.
* The link the code encodes is additionally displayed as **readable text** next to it. A phone that cannot scan, an attendee joining late, and a trainer dictating the address over a call all need the address in a form that is not an image.

*The copy action*

* A control copies the link into the clipboard, so that the trainer can paste it into a chat, a mail or a learning platform.
* The trainer receives an explicit confirmation that the copy happened. A control that silently does nothing is indistinguishable from one that failed.
* Copying can be refused by the browser — the clipboard is available only in a secure context, so a deployment reached over plain HTTP has none. In that case the page says that copying is unavailable and leaves the link selectable as text; the QR code and the link stay usable.

*Session without questions*

* A session whose specification contains no question yields a link that fails as soon as an attendee opens it — creating an attempt for it is refused.
* The page therefore warns the trainer when the session has no questions, before the code is projected. It still shows the code: the requirement is to make the situation visible, not to prevent publishing.

*Read-only*

* The page performs no write operation. Opening it, copying the link and leaving it changes no session, attempt or answer.

Acceptance Criteria:

*Reaching the page*

* The entry of a session in the session list links to the publish page of that session, next to the link to its statistics.
* The publish page can be opened directly by its address and survives a reload.
* The page is addressed by the session's public id, never by its name.
* Opening the page for an unknown session shows the not-found handling of the other session views rather than an empty code.

*The code and the link*

* The page displays a QR code that, when scanned, opens the start page of that session.
* The encoded address is absolute and reaches the start page from a device that is not the trainer's.
* The same address is displayed as readable text on the page.
* The QR code is generated without calling the API.
* The code is displayed large enough and in sufficient contrast to be scanned when projected, and stays square across window sizes.
* The name of the session — its public id when it has none — is displayed together with the code.

*The copy action*

* Activating the copy control places the session's link in the clipboard.
* A successful copy is confirmed to the trainer.
* Where the browser denies clipboard access, the page says so and the link remains selectable as text.

*What must not appear*

* The page discloses no other session, no dashboard figure and no question or solution of the session.
* The page is not reachable without trainer authentication ([REQ_8](REQ_8_Trainer_Access_Control.md)).
* The start page the code leads to stays reachable **without** any authentication, exactly as it is today.

*Session state*

* A session with an empty specification is published with a visible warning that it has no questions.
* Publishing changes nothing: the session, its attempts and its answers are identical before and after, and the link is valid whether or not the page was ever opened.

## Open points

* ~~**Which origin the encoded URL carries.**~~ **Decided:** the code carries `window.location.origin`, and the **deployment** is responsible for serving the UI under an address the attendees can reach. There is no configuration entry for it. The consequence is explicit and has to be known by whoever deploys: a trainer running the UI on `localhost` produces a QR code that points every phone at itself. Revisit by adding a `publicBaseUrl` to the frontend environment if a deployment ever needs the code to differ from the address the trainer browses.
* ~~Which QR library to use, and its licence.~~ **Decided:** `qrcode` (MIT), rendered through `toString(..., { type: 'svg' })` so the code scales to any projector size without blurring. It is CommonJS, so it is declared in `allowedCommonJsDependencies` in `angular.json`; it adds roughly 38 kB to the raw bundle.
* Whether a fullscreen presentation mode is needed. This requirement asks only that the code be large and legible; if trainers project a browser window with visible toolbars, a code-only fullscreen view is the natural follow-up.
* Whether the link should also be offered as a short address or a numeric join code. Public ids such as `isaqb-pool` are typable, but a generated UUID is not — an attendee who cannot scan is left retyping 36 characters. Related to the guessability open point of [REQ_8](REQ_8_Trainer_Access_Control.md), which pulls in the opposite direction.
* Whether publishing should be reachable for a session while an attempt of it is running. Nothing forbids it today and nothing breaks; it is listed here only because "publish" suggests a one-time act, which this requirement deliberately does not make it.
