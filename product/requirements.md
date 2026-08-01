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