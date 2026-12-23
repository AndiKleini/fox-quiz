# REQ_7 Find and Navigate to Statistics Session

A page that lists all available sessions and lets the trainer find one and navigate to its
statistics. It is the entry point into the session dashboard
([REQ_5](REQ_5_Session_Dashboard.md)) — without it a trainer has to know a session's public id by
heart. The entry of a session carries a second link, to the publish view
([REQ_9](REQ_9_Publish_Session_To_Quizzers)), so that the page is the one place from which a session
is reached at all.

Like the dashboard it reaches, this page is **trainer-facing** and must not be reachable by a
quizzer — see [REQ_8](REQ_8_Trainer_Access_Control.md). A list of all sessions is also a list of all
quiz links.

## Scope of this iteration

This requirement covers **finding a session and opening it**: listing, searching and navigating to
the views that belong to a session. Creating and replacing sessions by uploading a file is started
from this page as well, but is specified in [REQ_11](REQ_11_Upload_Session.md). Deleting a session is not
covered: it needs a decision about the attempts and answers already recorded for it.

Apart from that upload the page performs no write operation: opening it, searching in it and
leaving it changes no session, attempt or answer.

## Session name

A session carries a **name** in addition to its public id. The two are different things and both are
needed:

* The **public id** is the technical identifier. It appears in the quizzer's link and in every API address, and it must stay stable — changing it invalidates links that are already handed out.
* The **name** is the human-readable text the trainer searches and recognises, e.g. *"iSAQB Pool (45 Fragen)"*. It is mandatory and unique ([REQ_10](REQ_10_Make_Session_Name_Unique.md)), but it may be changed without breaking anything, and it addresses nothing.

Behavior:

*Listing*

* The page lists all available sessions. Each entry shows the session's name, its public id and the number of questions of its specification.
* The public id is shown in addition to the name. It is what the trainer pastes into a quiz link and what appears in the address of the dashboard, so it must be readable without opening the session.
* The question count is the number of questions of the session's specification — the same number the dashboard reports ([REQ_5](REQ_5_Session_Dashboard.md)). It is part of the list entry itself, not something the page fetches per session afterwards.
* The list loads incrementally while scrolling, in the same slice contract the question list of [REQ_5](REQ_5_Session_Dashboard.md) uses: a slice knows its index, its size, the total number of entries and whether it is the last one.

*Order*

* The list is ordered by name, case-insensitively, so that the same session is found in the same place across visits.
* Names are unique, but they may differ in case only, so a case-insensitive order by name alone is **not a total order**. The order is completed by the public id. Without that tie-break, two such sessions may be returned in a different relative order for two consecutive slice requests — an incrementally loaded list then shows one of them twice and silently skips another.
* The order is the same whether the list is filtered or not; a search narrows the list, it does not re-rank it.

*Search*

* A search field filters the list.
* The search matches the name and the public id.
* The search is a full text search: it matches on any part of the name or the public id, not only on its beginning, and it is case-insensitive. Case-insensitivity is a property of this requirement, not of the underlying store — it holds regardless of how that store compares strings by default.
* A search term consisting of several words matches a session if each of these words appears anywhere in its name or public id, regardless of their order.
* Leading, trailing and repeated whitespace in the term is not significant. A term consisting only of whitespace is an empty term.
* The result list updates as the trainer types; the search does not need to be confirmed.
* An empty search term shows all sessions again.
* The search is applied to **all** sessions, not to the entries loaded so far. Filtering only the already loaded slices would make the result depend on how far the trainer happened to have scrolled before typing.
* The figures of the list — the total number of entries, and whether the last slice has been reached — refer to the sessions matching the term, not to all sessions.
* Changing the term restarts the list: the loaded entries are discarded and loading begins at the first slice. A slice arriving for a term the trainer has meanwhile changed is discarded, so that a slow response for an earlier term can never be shown under a later one.

*Selection*

* Each entry offers a link to the **statistics** of the session — the session dashboard of [REQ_5](REQ_5_Session_Dashboard.md).
* Each entry offers a link to the **publish** view of the session ([REQ_9](REQ_9_Publish_Session_To_Quizzers)), from which the trainer hands the quiz to the attendees. The two links sit next to each other on the entry: statistics is where a conducted session is read, publish is where a session is started.
* This page owns the link, not the publish view behind it — what that view shows is [REQ_9](REQ_9_Publish_Session_To_Quizzers)'s matter. As long as REQ_9 is not realised the control is shown as not yet available rather than leading to an address that does not answer; a link into nothing is worse than a visibly pending one.
* Every navigation out of this page addresses the session by its public id, never by its name — names are not stable.

*States*

* Three states of the list are distinguishable from one another: the list is still loading, no session exists at all, and no session matches the search term.
* An empty search result is explicit and names the term that produced it, so that it cannot be mistaken for an empty or broken page.
* While a further slice is being loaded, that is distinguishable from having reached the end of the list.

*Existing sessions*

* The sessions created by the seed data receive a name, so that the page is useful on a freshly seeded database. These are four: the default seed session (public id `11111111-2222-3333-4444-555555555555`, 4 questions), the workshop session (`session-part-1-2`, 5 questions) and the two iSAQB sessions (`isaqb-all`, 38 questions, and `isaqb-pool`, 45 questions).
* The seeder skips a session that already exists, so it never overwrites a session the trainer has replaced by an upload ([REQ_11](REQ_11_Upload_Session.md)).
* Sessions stored without a name before [REQ_10](REQ_10_Make_Session_Name_Unique.md) was realised received their public id as name in a one-off migration.

Acceptance Criteria:

*Listing and order*

* The page lists all available sessions with name, public id and question count.
* The question count of an entry equals the number of questions of that session's specification, and matches the count the dashboard reports for the same session.
* The list is ordered by name irrespective of case, and the order is the same on repeated visits.
* Two sessions whose names differ in case only are ordered by their public id, and repeated loading of the list returns each session exactly once — no entry appears twice and none is skipped.
* The list loads incrementally while scrolling.

*Search*

* Entering a term filters the list to the sessions whose name or public id contains that term, irrespective of case.
* A term matching the middle of a name finds that session — the search is not restricted to the beginning.
* A term matching the public id of a session finds that session.
* A multi-word term finds a session whose name and public id together contain all words, in any order.
* A term with leading, trailing or repeated whitespace yields the same result as the same term without it, and a term of only whitespace yields the full list.
* The result list updates while typing, without a separate confirmation.
* Clearing the search term restores the full list.
* A search finds a matching session that had not been loaded yet, without the trainer having to scroll to it first.
* The reported total number of entries and the end of the list refer to the matching sessions while a term is entered.
* Changing the term while a slice for the previous term is still outstanding never shows entries of the previous term.

*Selection*

* The entry for a session has a link to the statistics page, which navigates to the session dashboard of that session, addressed by its public id.
* The entry for a session has a link to the publish page ([REQ_9](REQ_9_Publish_Session_To_Quizzers)), next to the statistics link; while REQ_9 is not realised the control is visibly unavailable and navigates nowhere.

*States*

* A term matching no session produces an explicit empty result, distinguishable from a list that is still loading and from a database without any session.

*Data and access*

* Every session created by the seed data has a name.
* Apart from the upload of [REQ_11](REQ_11_Upload_Session.md) the page performs no write operation — opening, searching and leaving it changes no session, attempt or answer.
* The page is not reachable without trainer authentication ([REQ_8](REQ_8_Trainer_Access_Control.md)).

## Open points

* Which concrete names the four seeded sessions receive. *"iSAQB Pool (45 Fragen)"* is the shape the requirement uses as its example; the wording is a product decision and does not affect any acceptance criterion.
* Where the trainer-only endpoints live. The session list is trainer-only, while `GET /session/{publicId}` must stay reachable for the quizzer, and the dashboard of [REQ_5](REQ_5_Session_Dashboard.md) already sits below that same public prefix as `/session/{publicId}/dashboard`. Protecting by path prefix would be the cheapest and least forgettable rule; protecting an enumerated list of endpoints leaks as soon as one is forgotten. The layout is decided in [REQ_8](REQ_8_Trainer_Access_Control.md), which owns the protection rule; this requirement only records that the two kinds of endpoint are currently interleaved.
* Deleting a session — deferred with the scope above. It needs a decision about the attempts and answers of the session.
* Substring matching cannot use an ordinary index — the search reads all sessions. That is unproblematic at the expected scale of tens of sessions, and it is the point at which to reconsider if a deployment ever holds thousands.
