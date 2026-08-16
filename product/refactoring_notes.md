# Comprises notes/idaed for refactoring

* Make attemptry independent from question type. The type could be revealed on the get question first which could be called by another context then the attempt context. This required ng refactoring an server refactoring as well.
* Verify whether the table quiz_specification is necessary. Contains only an id.
* Refactor the css styles similarities between Single and Multi Pick components.
* Verify why the SeedDataInitializer maps type null to SINGLE_PICK (compare methdo private static QuestionType typeOf(QuestionDto dto) {...})
* Make the unit tests more readable.
* Introduce Ids for the correct options in the JSON mapping
* Adapt the naming of category parameters in decision question to POSITIVE and NEGATIVE.

## Done 
* (done) Make the design of the decision questions nicer