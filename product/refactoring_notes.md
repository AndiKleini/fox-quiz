# Comprises notes/idaed for refactoring

* (Maintainability) Make attempt independent from question type. The type could be revealed on the get question first which could be called by another context then the attempt context. This required ng refactoring an server refactoring as well.
* (Maintainability) Verify whether the table quiz_specification is necessary. Contains only an id.
* (Maintainability) Refactor the css styles similarities between Single and Multi Pick components.
* Verify why the SeedDataInitializer maps type null to SINGLE_PICK (compare method private static QuestionType typeOf(QuestionDto dto) {...})
* (Maintainability) Make the unit tests more readable of the ng components and document the component states in runtime view.
* (Maintainability) Introduce Ids for the correct options in the JSON mapping. Right now this is matched by strings only.
* (Maintainability) Adapt the naming of category parameters in decision question to POSITIVE and NEGATIVE.
* (Maintainability) Make the modelling of the decision questions more explicit. It is problematic that the state cannot distinguished between wrong category was selected and unselected. I fear that this could be difficult to understand.
* (Maintainability) The calculation of the number of finished attempts is too complicated and expensive. Once an attempt is completed we should store this explicitly to the entity.
* (Performance/Ux) Add debounce time for search requests for sessions.
* (Maintainability) Make session catalogue as a dedicates entity so that the controllers quizSession and SessionCatalogue cannot interfere.
* (Maintainability) The seed initializer is X-context. Maybe we create a separate initializer for each ctx.
* (Maintainability) The QuizAttemptService does not handle the situation where question specifications are missing (compare: toQuestionDescriptors()) a dedicated exception should be raised.

## Done 
* OBSOLETE (will be realized via API file upload feature) (Maintainability) Use a QuestionFactory in the SeedDataInitializer. Question creation (type selection, options, validation) belongs to the questions domain, not to the seeder.
* (Maintainability) Remove the 404 dependency from the QuestionService. HTTP status codes should not be known by the application service.
* (Maintainability) Remove the HTTP status codes from the QuizAttemptService. The service throws domain exceptions which are mapped to status codes by the QuizAttemptExceptionHandler.
* (Maintainability) Remove the HTTP status codes from the QuizSessionService. The service throws domain exceptions which are mapped to status codes by the QuizSessionExceptionHandler.
* (done) Make the design of the decision questions nicer