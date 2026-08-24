# REQ_7 Manage Session

A page that lists all currently available sessions and lets the trainer find one and open its
statistics. It is the entry point into the session dashboard
([REQ_5](REQ_5_Session_Dashboard.md)) — without it a trainer has to know a session's public id by
heart.

Like the dashboard it reaches, this page is **trainer-facing** and must not be reachable by a
quizzer — see [REQ_8](REQ_8_Trainer_Access_Control.md). A list of all sessions is also a list of all
quiz links.

## Session name

A session carries a **name** in addition to its public id. The two are different things and both are
needed:

* The **public id** is the technical identifier. It appears in the quizzer's link and in every API address, and it must stay stable — changing it invalidates links that are already handed out.
* The **name** is the human-readable label the trainer searches and recognises, e.g. *"iSAQB Pool (45 Fragen)"*. It is not unique and it may be changed without breaking anything.

This is an addition to the domain: the session currently has only a public id. Sessions created at
runtime through the session endpoint have a generated UUID as public id, which is unusable as a
label, so a name must be supplied or derived when a session comes into existence.

Behavior:

*Listing*

* The page lists all available sessions. Each entry shows at least the session name, its public id and the number of questions of its specification.
* The list has a stable, predictable order — by name — so that the same session is found in the same place across visits.
* Sessions without a name fall back to their public id as the displayed label, so that no session can become invisible or unreachable through a missing name.
* The list loads incrementally while scrolling, consistently with the question list of [REQ_5](REQ_5_Session_Dashboard.md).

*Search*

* A search field filters the list by session name.
* The search is a full text search over the session names: it matches on any part of the name, not only on its beginning, and it is case-insensitive.
* A search term consisting of several words matches a session whose name contains all of these words, regardless of their order.
* The result list updates as the trainer types; the search does not need to be confirmed.
* An empty search term shows all sessions again.
* A search term matching no session shows an explicit empty result, distinguishable from a session list that is still loading.

*Selection*

* Selecting a session navigates to the session dashboard ([REQ_5](REQ_5_Session_Dashboard.md)) of that session.
* The dashboard is addressed by the session's public id, not by its name — names are neither unique nor stable.

*Existing sessions*

* The sessions created by the seed data receive a name, so that the page is useful on a freshly seeded database. This concerns the default seed session, the workshop sessions and the two iSAQB sessions (`isaqb-all`, `isaqb-pool`).

Acceptance Criteria:

* The page lists all available sessions with name, public id and question count.
* The list is ordered by name and the order is the same on repeated visits.
* A session without a name is listed with its public id as label and is selectable like any other.
* The list loads incrementally while scrolling.
* Entering a term filters the list to the sessions whose name contains that term, irrespective of case.
* A term matching the middle of a name finds that session — the search is not restricted to the beginning of the name.
* A multi-word term finds a session whose name contains all words in any order.
* The result list updates while typing, without a separate confirmation.
* Clearing the search term restores the full list.
* A term matching no session produces an explicit empty result rather than an empty page.
* Selecting a session navigates to the session dashboard of that session, addressed by its public id.
* Every session created by the seed data has a name.
* The entry for a session has a link to statistics page.
* The entry for a session has a link to publish page (this page was not yet designed and is a future requirement).
* The page is not reachable without trainer authentication ([REQ_8](REQ_8_Trainer_Access_Control.md)).

## Open points

* Whether the trainer can **create**, **rename** or **delete** sessions from this page. The requirement title says "Manage Session" but the described scope is list, search and open. Renaming is the natural next step; deletion needs a decision about the attempts and answers belonging to the session. Assumed out of scope here.
* Which name the ~4 existing seeded sessions should receive — the seeder currently identifies them only by public id.
* Whether the session endpoint that creates a session at runtime should require a name. It is a candidate for removal anyway (see the API review), which would make the question moot.
