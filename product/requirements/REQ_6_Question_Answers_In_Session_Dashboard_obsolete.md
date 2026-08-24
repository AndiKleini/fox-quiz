# REQ_6 Question Answers in Session Dashboard (obsolete)

This requirement is an improvement of the session dashboard ([REQ_5](REQ_5_Session_Dashboard.md)).
It enriches the dashboard with a detail view per question that shows the correct solution together
with how the quizzers actually answered — which option was picked correctly and incorrectly, and how
many correct and incorrect answers the question received.

Like the dashboard itself, this view is **trainer-facing** and discloses the solution of a question.
It must never be reachable by a quizzer — see [REQ_8](REQ_8_Trainer_Access_Control.md).

## Precondition

The session dashboard displays an overview of the questions of the underlying session, and it is
visible whether a question was answered correctly by all quizzers or not
([REQ_5](REQ_5_Session_Dashboard.md)).

## Specification

Behavior:

*Navigation*

* The representation of a question in the dashboard list is clickable and navigates to the detail view of that question.
* The detail view is addressed by session and question, so that it can be opened directly from a link and survives a page reload.
* Returning from the detail view leads back to the dashboard at the position the trainer left it — the endless-scrolling list of [REQ_5](REQ_5_Session_Dashboard.md) is not reset to the top.

*Presentation*

* The detail view shows the question in its **evaluated** state: title, text, all options, and for every option whether it belongs to the correct solution.
* The already existing components for SinglePick, MultiPick and Decision questions are reused. The component matching the question's type renders the question, using the same visual language for correct and wrong that the quizzer sees after submission.
* The components are used in a read-only mode: no option can be selected, deselected or re-mapped, and the submit/next button of [REQ_2](REQ_2_Unified_Submit_Next_Button.md) is not shown. The detail view is a report, not an attempt.
* For a Decision question the two categories are labelled with the category names defined by the question, in the order defined by the question, exactly as during the attempt ([REQ_4](REQ_4_Decision_Questions.md)).

*Figures*

* The detail view shows the number of correct and the number of incorrect answers to the question, using the same counting rules as [REQ_5](REQ_5_Session_Dashboard.md).
* For every option the detail view shows how many of the counted answers picked it, alongside the marker stating whether picking it is correct. This makes the difference between "nobody knew the answer" and "everybody fell for one specific distractor" visible.
* For a Decision question, *picked* means mapped to the first category of the question, and the figures are labelled with that category's name rather than with a generic wording.
* Correct and incorrect figures always refer to the whole answer, per-option figures always to the single option. Both are shown so that an all-or-nothing failure can be traced back to the option that caused it.

*Data delivery*

* The correct solution of a question is **not** part of the question data delivered to a quizzer before submission ([REQ_3](REQ_3_MultiPick_Questions.md), [REQ_4](REQ_4_Decision_Questions.md)). The detail view therefore cannot be served by the existing question endpoint; it requires its own trainer-only representation that carries the solution and the figures together.

*Empty state*

* The detail view can be opened when no attempt has been carried out so far. In that case the number of correct and incorrect answers is zero and the number of picks of every option is zero.
* The correct solution is still shown in the empty state — it does not depend on any answer having been submitted.

Acceptance Criteria:

* A question in the dashboard list is clickable and navigates to the detail view of that question.
* The detail view can be opened directly by its address and survives a reload.
* Navigating back from the detail view returns to the dashboard without resetting the scroll position of the question list.
* The detail view renders the question through the existing SinglePick, MultiPick or Decision component, chosen by the question's type.
* Every option is shown as correct or wrong according to the question definition, in the same visual language a quizzer sees after submission.
* No option can be selected, deselected or re-mapped in the detail view, and no submit or next button is displayed.
* A Decision question shows its own two category labels, in the question's order.
* The number of correct and the number of incorrect answers to the question is displayed.
* For every option the number of answers that picked it is displayed together with whether picking it is correct.
* For a Decision question the per-option figures are labelled with the question's first category name.
* Opening the detail view for a session without any attempt shows the correct solution with all counts at zero.
* The correct solution is served only through the trainer-only representation and never through the question endpoint used during an attempt.
* The detail view is not reachable without trainer authentication ([REQ_8](REQ_8_Trainer_Access_Control.md)).

## Open points

* Whether the detail view should list the individual attempts that answered the question (who answered what) or stay purely aggregate. Aggregate is assumed here; per-attempt detail would raise a participant-privacy question that the anonymous attempt model does not currently answer.
