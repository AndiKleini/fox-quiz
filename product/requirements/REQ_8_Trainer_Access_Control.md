# REQ_8 Trainer Access Control

The session dashboard ([REQ_5](REQ_5_Session_Dashboard.md)), the question detail view
([REQ_6](REQ_6_Question_Answers_In_Session_Dashboard.md)) and the session list page
([REQ_7](REQ_7_Find_And_Navigate_To_Statistics_Session.md)) all disclose information that must not
reach a quizzer: the correct solution of every question, and the list of all sessions and thereby
all quiz links. They introduce the first distinction between two kinds of user this system has ever
had.

This requirement establishes that distinction. It is a **dependency** of REQ_5, REQ_6 and REQ_7 —
none of them can be released to a publicly reachable deployment without it.

## The two roles

* A **quizzer** is anonymous. They receive a link, start an attempt and answer questions. They never authenticate, and nothing about that flow changes.
* A **trainer** is authenticated. They see the dashboards, the question solutions and the session list. They never take part in an attempt through these views.

There is deliberately no per-quizzer identity and no per-trainer authorisation beyond "is a trainer".
Attempts stay anonymous — see the open point in
[REQ_6](REQ_6_Question_Answers_In_Session_Dashboard.md).

Behavior:

*Protected surface*

* Every view and every endpoint that serves session statistics, question solutions or the session list requires an authenticated trainer.
* An unauthenticated request to a protected endpoint is rejected. The rejection does not disclose whether the addressed session or question exists.
* The quiz-taking flow — retrieving a session, creating an attempt, retrieving a question, submitting an answer, advancing to the next question — stays reachable without authentication.

*No solution outside the protected surface*

* No endpoint reachable without trainer authentication may disclose the correct options of a question, neither directly nor by inference.
* This includes the answer submission response. Today it returns the correct options for the question it was given, and it accepts **any** question id together with **any** attempt — so the complete solution set of a session can be read out without answering anything. Submitting an answer must therefore be restricted to a question that is part of the addressed attempt's specification, and a question must be answerable at most once per attempt.
* The correct solution of a question stays available to the quizzer for the question they just answered — that is the result display the quiz flow depends on ([REQ_3](REQ_3_MultiPick_Questions.md), [REQ_4](REQ_4_Decision_Questions.md)). What must not remain possible is obtaining it for a question that was not answered in that attempt.

*Trainer authentication*

* A trainer authenticates before reaching any protected view; an unauthenticated visit leads to the authentication step and, once completed, on to the originally requested view.
* A trainer's session ends after an idle period and can be ended deliberately.
* Credentials are never part of an address, and no protected data is cached in a way that survives the end of the trainer's session.

Acceptance Criteria:

* An unauthenticated request to a dashboard, question detail or session list endpoint is rejected and returns no session, question, statistic or solution data.
* A rejection for a non-existent session is indistinguishable from a rejection for an existing one.
* An authenticated trainer reaches all three views.
* Retrieving a session, creating an attempt, retrieving a question and submitting an answer all still work without any authentication.
* No response to an unauthenticated request contains the correct options of a question the requester has not answered in the addressed attempt.
* Submitting an answer for a question that is not part of the addressed attempt's specification is rejected.
* Submitting a second answer for a question already answered within the same attempt is rejected.
* A quizzer still receives the correct solution for the question they just answered, and the result display of REQ_3 and REQ_4 is unchanged.
* An unauthenticated visit to a protected view leads to authentication and afterwards to the originally requested view.
* A trainer session expires after an idle period and can be ended deliberately.

## Open points

* Which authentication mechanism to use. The deployment is a single trainer-operated instance, so a single shared credential may be sufficient; multiple named trainer accounts would be the next step up. This choice does not affect any acceptance criterion above.
* Whether existing quiz links should additionally become unguessable. Public ids such as `isaqb-all` are trivially guessable, so anyone can start an attempt on any session. That is acceptable while attempts are anonymous and carry no score, but it interacts with any future per-quizzer result.
* The answer-submission hardening described above is also recorded as a finding in [review-api-render-2026-08-16.md](../review-api-render-2026-08-16.md); it should be implemented once, not twice.
