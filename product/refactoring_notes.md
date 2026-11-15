# Refactoring Notes

Open refactoring tasks, ordered by priority. Within a priority level, tasks are listed in the
suggested order of implementation. Each task names the quality goal it serves.

## P1 – Correctness and security

## P2 – Structural enablers

### (Will be done before initial deployment to be prepared for changes) Introduce schema migrations (Maintainability) 
- **Problem:** The schema is managed by `spring.jpa.hibernate.ddl-auto=update`, which can neither
  drop tables or columns nor backfill data.
- **Proposal:** Introduce Flyway with a baseline of the current schema.
- **Enables:** All tasks below that change the schema.

### Store the completion of an attempt explicitly (Maintainability/Performance)
- **Problem:** Whether an attempt is finished is computed on every request, and the rule is
  implemented twice (`QuizAttemptService.getAttempt` and
  `SessionDashboardService.countFinishedAttempts`). The dashboard loads all answers of a session
  just to count finished attempts.
- **Proposal:** Store the completion on the attempt entity once its last answer is submitted.
- **Depends on:** Schema migrations.

## P3 – Domain modelling

### Model the state of decision questions explicitly (Maintainability)
- **Problem:** The state cannot distinguish between "wrong category selected" and "nothing
  selected", which makes the model hard to understand.
- **Proposal:** Introduce an explicit state for each statement.

### Make attempts independent of the question type (Maintainability)
- **Problem:** The attempt context knows the type of each question.
- **Proposal:** Reveal the type only when the question itself is fetched, by a context other
  than the attempt context. Requires refactoring in both UI and API.
- **Depends on:** The `quiz_specification` decision.

### Identify correct options by id in the seed JSON (Maintainability)
- **Problem:** Correct options are matched against options by their text.
- **Proposal:** Introduce option ids. Check first whether this is superseded by the planned
  question file upload.

### Split the seed initializer per context (Maintainability)
- **Problem:** `SeedDataInitializer` spans several bounded contexts.
- **Proposal:** Introduce one initializer per context. Check first whether this is superseded by
  the planned question file upload.

## P4 – Hygiene

### Share the CSS of the Single and Multi Pick components (Maintainability)

### Improve readability of the Angular component tests (Maintainability)
- **Proposal:** Restructure the component tests and document the component states in the
  runtime view.

### Consolidate the `SessionNotFoundException` mappings (Maintainability)
- **Problem:** The exception is mapped in three exception handlers.

### Use English-only test data and fix test names (Maintainability)
- **Problem:** Some API tests still use German test data (e.g. `gibtesnicht`), and
  `getDashboard_when_sesssaveion_not_exists_returns_404` contains a typo.

### Update the README (Maintainability)
- **Problem:** The README is partially stale (mentions Karma / `ng test`; the project uses Jest).

### Remove the single pick bridge from the answer submission (Maintainability)
- **Problem:** `QuizAttemptService.submitAnswer` still sends the scalar `selectedOptionId`
  next to `selectedOptionIds`, and maps the response through `toOptionIds`, which falls back
  to the scalar `selectedOptionId` / `correctOptionId`. The API has delivered the id lists
  since REQ_3: `AnswerSubmissionDto` ignores the scalar field and `AnswerDto` no longer
  sends it, so the bridge is dead code.
- **Proposal:** Send only `{ questionId, selectedOptionIds }`, make both id lists required
  in `AnswerResponse`, delete `toOptionIds` and the BRIDGE comment, and remove the spec
  `submitAnswer_when_response_holds_scalar_option_ids_maps_them_to_single_element_lists`.

## Done
- Remove the HTTP status codes from `SessionCatalogService` and `SessionDashboardService`. The
  services throw `SessionNotFoundException`, which is mapped by controller-specific exception
  handlers.
- Error responses no longer echo client-supplied ids; exception handlers return fixed texts.
- Remove the 404 dependency from the `QuestionService`. HTTP status codes should not be known by
  the application service.
- Remove the HTTP status codes from the `QuizAttemptService`. The service throws domain
  exceptions which are mapped to status codes by the `QuizAttemptExceptionHandler`.
- Remove the HTTP status codes from the `QuizSessionSer
- ### Map client-caused errors to 4xx instead of 500 (Correctness)
  **Problem:** `QuestionIsNotPartOfSpecificationException` and
  `QuestionInAttemptNotFoundException` are caused by a client submitting an invalid question idvice`. The service throws domain
  exceptions which are mapped to status codes by the `QuizSessionExceptionHandler`.
- Make the design of the decision questions nicer.
- OBSOLETE (will be realized via the question file upload feature): Use a `QuestionFactory` in
  the `SeedDataInitializer`. Question creation belongs to the questions domain, not to the seeder.
  ### Raise a dedicated exception for missing questions in an attempt (Maintainability)
- **Problem:** `QuizAttemptService.toQuestionDescriptors()` silently filters out question ids
  whose question no longer exists. An attempt then shows fewer questions than its specification
  defines, and the inconsistency goes unnoticed.
  **Proposal:** Raise a dedicated domain exception and map it in `QuizAttemptExceptionHandler`.
- Map a submitted question outside the specification to `422 Unprocessable Entity` instead of
  `500`. `QuestionInAttemptNotFoundException` stays `500`, as it signals a server-side
  inconsistency.
- Remove the request path from the default error response. A custom `ErrorAttributes` bean
  (`ErrorAttributesConfig`) drops `path`, so errors not handled by our exception handlers no
  longer echo the request URI.
- Reject seed questions without a type. `SeedDataInitializer.typeOf(QuestionDto)` no longer maps
  a missing `type` to `SINGLE_PICK`.
- Debounce the session search (Performance/UX)
  **Problem:** Every keystroke in the session catalogue search triggers a request. Stale
  responses are already discarded, but the requests are still sent.
- **Proposal:** Add a debounce time to the search input.
- Merge the session catalogue into the session resource (Maintainability). `GET /session/{publicId}`
  returns the list-item shape (`publicId`, `name`, `questionCount`), `/invitation` is removed, and
  `SessionCatalogController` and `SessionCatalogExceptionHandler` are merged into
  `QuizSessionController` and `QuizSessionExceptionHandler`. The collision test is deleted. See the
  ADR on the session resource in the architecture documentation.
- ### Verify whether the table `quiz_specification` is necessary (Maintainability)
- **Problem:** The table contains only an id.
- **Proposal:** Decide whether the specification can be folded into the session.
- **Depends on:** Schema migrations.
