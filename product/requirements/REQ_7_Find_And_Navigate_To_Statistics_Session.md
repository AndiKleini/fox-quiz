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
the views that belong to a session. It does **not** cover creating, renaming or
deleting a session. Those are write operations on the session and carry their own decisions — what a
session is created from, and what deleting one does to the attempts and answers already recorded for
it. None of them is needed to make the dashboard of [REQ_5](REQ_5_Session_Dashboard.md) reachable,
which is the purpose of this page. They are deferred to a separate requirement.

The page therefore performs no write operation of its own: opening it, searching in it and leaving
it changes no session, attempt or answer.

## Session name

A session carries a **name** in addition to its public id. The two are different things and both are
needed:

* The **public id** is the technical identifier. It appears in the quizzer's link and in every API address, and it must stay stable — changing it invalidates links that are already handed out.
* The **name** is the human-readable label the trainer searches and recognises, e.g. *"iSAQB Pool (45 Fragen)"*. It is not unique, it may be changed without breaking anything, and it addresses nothing.

This is an addition to the domain: the session currently has only a public id. Two consequences
follow from the name being neither unique nor mandatory, and they carry through the whole
requirement:

* A session **without** a name is a valid session. Sessions created at runtime through the session endpoint have a generated UUID as public id and no name at all, so the page must work for them.
* The name can never be used to address a session, to establish identity, or to order the list on its own.

*Displayed label*

* The **label** of a session is its name, or its public id when it has no name.
* Everything the trainer sees, orders by and searches for is the label — not the name. Ordering and searching by name alone would leave a nameless session listed but neither findable nor predictably placed, which is exactly the state the fallback is meant to prevent.

Behavior:

*Listing*

* The page lists all available sessions. Each entry shows the session's label, its public id and the number of questions of its specification.
* The public id is shown even when the session has a name. It is what the trainer pastes into a quiz link and what appears in the address of the dashboard, so it must be readable without opening the session.
* The question count is the number of questions of the session's specification — the same number the dashboard reports ([REQ_5](REQ_5_Session_Dashboard.md)). It is part of the list entry itself, not something the page fetches per session afterwards.
* The list loads incrementally while scrolling, in the same slice contract the question list of [REQ_5](REQ_5_Session_Dashboard.md) uses: a slice knows its index, its size, the total number of entries and whether it is the last one.

*Order*

* The list is ordered by label, case-insensitively, so that the same session is found in the same place across visits.
* Labels are not unique, so ordering by label alone is **not a total order**. The order is completed by the public id, which is unique. Without that tie-break, two sessions sharing a label may be returned in a different relative order for two consecutive slice requests — an incrementally loaded list then shows one of them twice and silently skips another.
* The order is the same whether the list is filtered or not; a search narrows the list, it does not re-rank it.

*Search*

* A search field filters the list.
* The search matches the **label**: the name and the public id. A session listed under its public id is therefore findable by the text that is displayed for it.
* The search is a full text search: it matches on any part of the label, not only on its beginning, and it is case-insensitive. Case-insensitivity is a property of this requirement, not of the underlying store — it holds regardless of how that store compares strings by default.
* A search term consisting of several words matches a session whose label contains all of these words, each anywhere in the label and regardless of their order.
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
* Every navigation out of this page addresses the session by its public id, never by its name — names are neither unique nor stable.

*States*

* Three states of the list are distinguishable from one another: the list is still loading, no session exists at all, and no session matches the search term.
* An empty search result is explicit and names the term that produced it, so that it cannot be mistaken for an empty or broken page.
* While a further slice is being loaded, that is distinguishable from having reached the end of the list.

*Existing sessions*

* The sessions created by the seed data receive a name, so that the page is useful on a freshly seeded database. These are four: the default seed session (public id `11111111-2222-3333-4444-555555555555`, 4 questions), the workshop session (`session-part-1-2`, 5 questions) and the two iSAQB sessions (`isaqb-all`, 38 questions, and `isaqb-pool`, 45 questions).
* The seeder is idempotent by public id — it skips a session that already exists. Adding names to the seed data therefore does **not** name the sessions of a database that was seeded before; those sessions would stay nameless and be listed under their public id. Naming the already existing sessions is an explicit step, not a side effect of extending the seed data.

Acceptance Criteria:

*Listing and order*

* The page lists all available sessions with label, public id and question count.
* The question count of an entry equals the number of questions of that session's specification, and matches the count the dashboard reports for the same session.
* A session without a name is listed with its public id as label and is selectable like any other.
* The list is ordered by label irrespective of case, and the order is the same on repeated visits.
* Two sessions with the same label are ordered by their public id, and repeated loading of the list returns each session exactly once — no entry appears twice and none is skipped.
* The list loads incrementally while scrolling.

*Search*

* Entering a term filters the list to the sessions whose label contains that term, irrespective of case.
* A term matching the middle of a label finds that session — the search is not restricted to the beginning.
* A term matching the public id of a session finds that session, whether or not the session has a name.
* A multi-word term finds a session whose label contains all words in any order.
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
* The page performs no write operation — opening, searching and leaving it changes no session, attempt or answer.
* The page is not reachable without trainer authentication ([REQ_8](REQ_8_Trainer_Access_Control.md)).

## Open points

* The ordering and the tie-break above assume that a session name is **not** unique — the list is ordered by label and completed by the public id so that an incrementally loaded list stays free of duplicates and gaps. [REQ_10](REQ_10_Make_Session_Name_Unique) intends to make the name unique. That does not invalidate the rule (the tie-break stays correct and is still needed while a nameless session is labelled by its public id), but it does decide whether the name may ever be treated as an identity. Until REQ_10 is realised, this requirement treats it as not unique.
* Which concrete names the four seeded sessions receive. *"iSAQB Pool (45 Fragen)"* is the shape the requirement uses as its example; the wording is a product decision and does not affect any acceptance criterion.
* How the already existing sessions of a running database get their names — a one-off migration, or a seeder that also updates the name of a session it finds. This is a decision about the seeding mechanism, not about this page.
* Where the trainer-only endpoints live. The session list is trainer-only, while `GET /session/{publicId}` must stay reachable for the quizzer, and the dashboard of [REQ_5](REQ_5_Session_Dashboard.md) already sits below that same public prefix as `/session/{publicId}/dashboard`. Protecting by path prefix would be the cheapest and least forgettable rule; protecting an enumerated list of endpoints leaks as soon as one is forgotten. The layout is decided in [REQ_8](REQ_8_Trainer_Access_Control.md), which owns the protection rule; this requirement only records that the two kinds of endpoint are currently interleaved.
* Creating, renaming and deleting a session — deferred with the scope above. Renaming is the natural next step and is cheap, because the name is not the identity of anything. Deletion needs a decision about the attempts and answers of the session.
* Whether the session endpoint that creates a session at runtime should require a name. While creation is out of scope, a session created through it is nameless and is listed under its public id, which is consistent with the fallback above. It is a candidate for removal anyway (see the API review).
* Substring matching cannot use an ordinary index — the search reads all sessions. That is unproblematic at the expected scale of tens of sessions, and it is the point at which to reconsider if a deployment ever holds thousands.
