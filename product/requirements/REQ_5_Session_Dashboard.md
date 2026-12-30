# REQ_5 Session Dashboard

A dashboard that displays statistical data for a conducted session. The trainer uses this data to
verify whether the attendees could answer the questions of the session correctly. It helps to
identify areas where the topic was not understood well and where the trainer should repeat their
lecture.

The dashboard is a **trainer-facing** view. It necessarily discloses the correct answer of every
question of the session and must therefore never be reachable by a quizzer — see
[REQ_8](REQ_8_Trainer_Access_Control.md).

A session is addressed by its public id, the same identifier the quizzer's link carries. The
dashboard is read-only: it never changes a session, an attempt or an answer.

Behavior:

*Session level figures*

* The dashboard shows the number of **started attempts** of the session — every attempt that was created for the session counts as started. There is no separate start action.
* The dashboard shows the number of **finished attempts** of the session. An attempt counts as finished when every question of the session's specification has been answered in it. This is the same rule the attempt itself already reports through its finished flag; both must not diverge.
* Both figures are shown as absolute numbers. Unfinished attempts are the difference between the two and need not be a separate figure.

*Question list*

* The dashboard lists every question of the session's specification, in the order defined by the specification.
* Each entry shows at least the question title, its id and its type (SinglePick, MultiPick, Decision).
* The **id** of the question is displayed on the accordion button, next to the title, so that the trainer can name a question towards the attendees without opening it.
* A question is **marked** when at least one submitted answer to it was incorrect — that is, when the question was *not* answered correctly by all quizzers who reached it. The mark is the trainer's entry point for "this topic needs repeating".
* A question that no quizzer has reached yet is not marked; it is shown as unanswered and is visually distinguishable from both the marked and the unmarked state.
* The list loads incrementally as the trainer scrolls (endless scrolling) rather than rendering all questions at once. The order stays stable across loads.

*Per-question figures*

* For each question the dashboard shows the number of **correct** and **incorrect** answers.
* An answer is correct exactly when the submitted selection equals the question's set of correct options. This is the same all-or-nothing rule the quiz itself applies (see [REQ_3](REQ_3_MultiPick_Questions.md) and [REQ_4](REQ_4_Decision_Questions.md)); a partially correct answer counts as incorrect.
* The denominator for a question is the number of answers **submitted for that question**, not the number of attempts of the session. Attempts that never reached the question are not counted — otherwise every question but the first would be diluted by attempts still in progress.
* At most one answer per attempt and question is counted. Should several answers for the same question exist within one attempt, the most recent one by submission timestamp is counted and the earlier ones are ignored.
* The options are hidden behind an accordion button. When the button is clicked, the statistics to the options are displayed.
* The expanded entry additionally shows the **text** of the question, above the options. The text is only shown in the expanded state — the collapsed list stays scannable and is carried by title and id alone.


*Per-option figures*

* For each option of a question the dashboard shows how many of the counted answers **picked** that option, and whether picking it was correct according to the question definition.
* The figure is a count plus its share of the answers counted for that question, so that a distractor which lures many quizzers is immediately visible.
* For SinglePick and MultiPick questions, *picked* means the option was part of the submitted selection.
* For Decision questions, *picked* means the option was mapped to the **positive** (first presented) category of the question, following the wire convention of [REQ_4](REQ_4_Decision_Questions.md). The remaining options were mapped to the negative category. The dashboard labels this with the question's own category names, never with a generic "selected".
* An option's correctness marker refers to the question definition, not to any individual answer: it states whether picking this option is part of the correct solution.

*Empty state*

* The dashboard is displayed for a session for which no attempt has been carried out so far.
* In that case the attempt figures are zero, every question is listed as unanswered, and all per-question and per-option counts are zero. The dashboard does not show an error and does not collapse to an "no data" placeholder — the question structure of the session is useful on its own.
* The same applies per question: a session with some answered and some unreached questions shows zeros for the unreached ones.

Acceptance Criteria:

* The dashboard of a session displays the number of started and the number of finished attempts.
* An attempt counts as finished if and only if every question of the session's specification has been answered in it, consistently with the finished flag reported for the attempt itself.
* Every question of the session's specification is listed, in specification order, with its title, its id and its type.
* The id of a question is displayed on its accordion button, in the collapsed as well as in the expanded state.
* Expanding a question displays the question text above the per-option figures; the collapsed question does not show the text.
* A question to which at least one incorrect answer was submitted is marked; a question answered correctly by everyone who reached it is not marked.
* A question that no quizzer has reached is shown as unanswered and is distinguishable from both a marked and an unmarked question.
* The question list loads incrementally while scrolling and keeps a stable order across loads.
* For each question the number of correct and incorrect answers is displayed, with correctness evaluated all-or-nothing.
* The figures of a question are relative to the answers submitted for that question, not to the number of attempts of the session.
* Two answers for the same question within the same attempt are counted once, using the most recent submission.
* For each option the number of answers that picked it, its share, and whether picking it is correct are displayed.
* For a Decision question the per-option figures are labelled with the question's own two category names, and "picked" corresponds to the positive category.
* A dashboard for a session without any attempt is displayed with all counters at zero and all questions listed as unanswered.
* The dashboard performs no write operation — calling it repeatedly changes no session, attempt or answer.
* The dashboard is not reachable without trainer authentication ([REQ_8](REQ_8_Trainer_Access_Control.md)).

## Open points

* Whether the per-question figures should also be expressed as a pass rate (e.g. "12 of 20, 60 %") in the list itself or only in the question detail ([REQ_6](REQ_6_Question_Answers_In_Session_Dashboard_obsolete.md)).
* Time-based statistics (min / max / average duration per session and per question) are deliberately **not** part of this requirement; they are tracked in [ideas.md](ideas.md). They would require a start timestamp on the attempt, which the domain does not carry today.
