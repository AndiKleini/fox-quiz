# Changes

Documents the necessary refactoring steps and changes.
## REQ_2

1. Add list of questions to the attempt dto. So that the client is aware of the question Ids specified by the session.
2. Instead of calling the attempt API on each step, in order to retrieve the next question, the client can get the id of the next question by it's javascript state.
3. The submit button is then combined with the next button. Submit moves out of single-pick component into the attempt component.

## REQ_3

1. Refactor interface for singlepick for Supporting different question types in step-attempt
2. Assume that the API returns additionally to the questionId also the type of questions so that the attempt component knows which control (e.g.: SinglePick / Multipick) should be rendered. Remove the bridges for the SinglePick from the component.
3. Extend the API so that questiontype is supported in the response of quiz-attenmpt get request.
4. Integrate support of question types in API: Return question types at get attempt (compare question-description type in ng) and question endpoints. Apply SINGLE_TABLE approach as storage schema.
5. Integrate MultiPick Questions in frontend
6. Refactor API to that single pick correct_option_id supports multiple options as well.
7. Integrate MultiPock Questions in API

## REQ_5

1. Add Get endpoint for session dashboard 
2. Create web control that displays the session data 
3. Deliver the question text with the dashboard question data and render question id and question text in the question accordion.

