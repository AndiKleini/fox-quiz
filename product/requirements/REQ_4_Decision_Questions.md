## REQ_4 Decision Questions

A new question type named decision-question needs to be established. The question type consists of a set of options similar to SinglePick and MultiPick questions. The question defines two opposing categories, and the quizzer has to map every option to one of them. The question is answered correctly if and only if every option was mapped to its correct category.

The two categories are part of the question definition, so every decision question can phrase its own classification, e.g. *is affected / is not affected*, *fits / not a fit*, *aligns / unaligned*. The categories are pure labels — they carry no meaning for the quiz engine beyond naming the two choices.

A Decision question is a third question type next to SinglePick and MultiPick. Like those, it is addressed by question id, takes part in the same quiz session and attempt, and is answered through the same submit/next flow (see [REQ_2](REQ_2_Unified_Submit_Next_Button.md)).

The difference to MultiPick is the unit of answering: MultiPick asks the quizzer to *pick a fixed number of options out of a set*, Decision asks for a *classification of every single option*. Consequently there is no selection count, no selection cap, and no option may be left unmapped.

Behavior:

*Presentation*

* A Decision question shows title, text and a list of options, like SinglePick and MultiPick questions. Each option offers the two categories of the question as mutually exclusive choices, labelled with the category names, instead of a radio button or a checkbox.
* The two categories are presented in the order defined by the question, identically for every option, so that the quizzer classifies along a stable axis.
* Every option starts unmapped. Unmapped is a distinct third state, it is neither of the two categories and it is visually distinguishable from both.
* The question states how many options are still unmapped (e.g. "2 of 5 options not yet classified"), so that the quizzer can see what is missing before submission.
* No hint about the solution is given: neither the number of options per category nor the identity of the options of a category is disclosed before evaluation. A Decision question may legitimately have all of its options in one category.
* The question carries a type discriminator (`DECISION`) so that the client can render the matching question component for each question of an attempt.

*Mapping*

* The quizzer may set and change the category of any option freely as long as the answer has not been submitted; switching between the two categories is possible in both directions and any number of times.
* The mappings of different options are independent of each other — mapping one option never enables, disables or changes another one.
* The order in which the options are mapped is irrelevant.
* Once an option has been mapped it cannot be reset to unmapped; only the opposite category can be chosen.

*Submission and evaluation*

* Submission is only possible when every option of the question has been mapped to a category. As long as at least one option is unmapped the submit button stays disabled.
* The correct category of an option is part of the question definition — every option of a decision question belongs to exactly one of the two categories.
* Evaluation is all-or-nothing: the answer is correct if and only if every single option was mapped to its correct category. A single misclassified option makes the whole answer incorrect, no matter how many options were classified correctly.
* The evaluation is performed by the backend on submission. The submitted mapping is persisted with the attempt, together with the submission timestamp.
* On the wire the options mapped to the positive (first presented) category are transported as the submitted option selection, exactly like for the other question types; the options of the negative category are the remaining options of the question. This is lossless because a submission is only accepted when every option has been mapped — the unmapped state never leaves the client.

*Result display*

* After submission the mapping is frozen (no option can be re-mapped).
* Each option is marked according to whether the category the quizzer mapped it to was the correct one — Decision questions grade the mapping per option, not the option itself.
* The correct category is shown for every option, so that the quizzer sees the intended classification of the whole option set.
* The submit button turns into the next button and reflects the overall correctness of the answer per [REQ_2](REQ_2_Unified_Submit_Next_Button.md) (green only if all options were classified correctly, red otherwise).

*Navigation*

* Clicking next advances to the next question of the attempt, or to the final step if the answered question was the last one — independent of the question types involved.
* A quiz session may mix SinglePick, MultiPick and Decision questions in any order.

Acceptance Criteria:

* A Decision question is rendered with the two categories of the question as choices per option, labelled with the category names defined by the question, and all options start unmapped.
* Two decision questions with different category labels each show their own labels; the labels are not hard coded in the client.
* The two categories appear in the same order for every option of a question.
* Unmapped options and options mapped to either category are visually distinguishable from each other.
* The number of still unmapped options is displayed and updates with every mapping.
* Neither the correct categories nor the number of options per category are contained in the question data delivered to the client before submission.
* Any mapping can be changed to the opposite category until the answer is submitted; changing one option leaves all other options untouched.
* The submit button is disabled as long as at least one option is unmapped, and becomes enabled as soon as the last option has been mapped.
* Submitting a mapping in which every option sits in its correct category is evaluated as correct.
* Submitting a mapping with at least one misclassified option is evaluated as incorrect, no matter how many options were classified correctly.
* A Decision question whose options all belong to the same category is evaluated by the same rule as a mixed one.
* After submission each option shows whether it was classified correctly, together with its correct category, and no mapping can be changed any more.
* The next button reflects the correctness of the Decision answer in the same way as for SinglePick and MultiPick questions (green = all options classified correctly, red = otherwise).
* The submitted mapping is stored with the quiz attempt and can be reconstructed from it for every option of the question.
* Clicking next advances to the next question of the attempt, or to the final step if it was the last question.
* SinglePick, MultiPick and Decision questions can be combined within one quiz session, each rendered by the component matching its type.
