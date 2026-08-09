# Changes

Documents the necessary refactoring steps and changes.
## REQ_2

1. Add list of questions to the attempt dto. So that the client is aware of the question Ids specified by the session.
2. Instead of calling the attempt API on each step, in order to retrieve the next question, the client can get the id of the next question by it's javascript state.
3. The submit button is then combined with the next button. Submit moves out of single-pick component into the attempt component.

## REQ_3

1. Refactor interface for questiontype for Supporting different question types in step-attempt