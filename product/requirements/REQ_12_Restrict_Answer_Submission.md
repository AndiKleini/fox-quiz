# REQ_12 Restrict Answer Submission

**Status: not decided whether this will be implemented.**

Submitting an answer is public and returns the correct options of the submitted question, because
the quizzer sees the result right after answering ([REQ_3](REQ_3_MultiPick_Questions.md),
[REQ_4](REQ_4_Decision_Questions.md)). The same response can be used to read out solutions. This
requirement limits that. It was split off from [REQ_8](REQ_8_Trainer_Access_Control.md) and is
independent of it.

## Current state

* An answer is only accepted for a question that belongs to the session of the attempt. This part of the finding in the [API review](../review-api-render-2026-08-16.md) is already implemented.
* The same question can be answered any number of times within one attempt. The most recent answer counts in the statistics ([REQ_5](REQ_5_Session_Dashboard.md)).
* The session id in the address of the submission is ignored. An answer is accepted even if the attempt belongs to a different session.

Behavior:

* A question can be answered at most once per attempt. A further answer is rejected with 409. The rejection does not contain the solution, and the stored answer stays unchanged.
* An answer is rejected with 404 if the attempt does not belong to the session in the address, the same way as when the attempt is retrieved.
* The response to an accepted answer stays unchanged and contains the solution of the answered question.

Acceptance Criteria:

* A second answer to the same question within one attempt is rejected, discloses no solution and changes no statistics.
* Of two simultaneous answers to the same question within one attempt, only one is accepted.
* The same question can be answered again in a new attempt.
* An answer whose attempt does not belong to the addressed session is rejected.
* The result display after an accepted answer is unchanged for all question types.

## What this does not achieve

Solutions can still be read out: anyone who knows a quiz link can start an attempt and submit an
arbitrary answer to each question once. As long as quizzers are anonymous and see the solution right
after answering, this cannot be prevented. The requirement mainly keeps an attempt from being
corrected afterwards, which makes the statistics more reliable.

## Open points

* Whether the requirement is worth implementing, given the limitation above.
* What a quizzer sees who returns to an already answered question, for example with the back button or by reloading the page. Today they can answer it again. With this requirement the UI would have to show the stored answer or continue with the next question.
