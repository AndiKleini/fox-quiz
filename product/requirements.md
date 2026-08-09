## REQ_1 Quiz Journey
The user gets a link for entering a quizz 
User submits the question and the correct answers are shown

## REQ_2 Unified Submit/Next Button

The Submit button shall be reused as the Next button after an answer has been evaluated, instead of displaying two separate buttons.

Behavior:

* Before submission: button reads "Submit" (default style).
* After submission: button reads "Next" and is styled with a green border/background if the answer was correct, or a red border/background if incorrect.
* Clicking the button in this state navigates to the next question.

Acceptance Criteria:

* Only one action button is visible at any time (no separate Submit/Next buttons).
* Button color reflects answer correctness (green = correct, red = incorrect) immediately after submission.
* Button label switches from "Submit" to "Next" after submission.
* Clicking "Next" advances to the following question.

## REQ_3 MultiPick Questions

The system has to support MultiPick questions where the quizzer has to select multiple options. The question is answered 100% successfully if and only if all correct options are selected. The number of correct options is visible to the quizzer.

A MultiPick question is a second question type next to the existing SinglePick question. Both types are addressed by question id, take part in the same quiz session and attempt, and are answered through the same submit/next flow (see REQ_2).

Behavior:

*Presentation*

* A MultiPick question shows title, text and a list of options, like a SinglePick question, but its options are rendered as checkboxes instead of radio buttons.
* The question states how many options have to be selected (e.g. "Select 3 of 5 options"). The number of correct options is derived from the question definition; the identity of the correct options is never disclosed before evaluation.
* The question carries a type discriminator (`MULTI_PICK`) so that the client can render the matching question component for each question of an attempt.

*Selection*

* The quizzer may select and deselect options freely as long as fewer than the required number of options are selected.
* As soon as the required number of options is selected, the remaining unselected options are disabled — the required number acts as a hard cap, an over-selection is not possible.
* Deselecting a selected option re-enables the remaining options again.
* Selection order is irrelevant.

*Submission and evaluation*

* Submission is only possible when exactly the required number of options is selected. With fewer selected options the submit button stays disabled.
* Evaluation is all-or-nothing: the answer is correct if and only if the set of selected options equals the set of correct options. Any other selection is incorrect, regardless of how many correct options it contains.
* The evaluation is performed by the backend on submission. The submitted selection is persisted with the attempt, together with the submission timestamp.

*Result display*

* After submission the options are frozen (no further selection or deselection is possible).
* Each option is marked according to the evaluation result: correct options are highlighted as correct, all remaining options are highlighted as wrong — the same visual language SinglePick uses today.
* The submit button turns into the next button and reflects the overall correctness of the answer per REQ_2 (green for a fully correct answer, red otherwise).

*Navigation*

* Clicking next advances to the next question of the attempt, or to the final step if the answered question was the last one — independent of the question types involved.
* A quiz session may mix SinglePick and MultiPick questions in any order.

Acceptance Criteria:

* A MultiPick question is rendered with checkboxes and shows the number of options to be selected.
* The correct options are not contained in the question data delivered to the client before submission.
* Selecting more options than required is not possible: after the required number of selections the remaining options cannot be selected any more.
* Deselecting an option makes the remaining options selectable again.
* The submit button is disabled until exactly the required number of options is selected.
* Submitting a selection that matches all correct options is evaluated as correct; every other selection — including a subset of the correct options — is evaluated as incorrect.
* After submission each option is shown as correct or wrong, and the selection can no longer be changed.
* The next button reflects the correctness of the MultiPick answer in the same way as for SinglePick questions (green = correct, red = incorrect).
* The submitted selection is stored with the quiz attempt.
* Clicking next advances to the next question of the attempt, or to the final step if it was the last question.
* SinglePick and MultiPick questions can be combined within one quiz session, each rendered by the component matching its type.
