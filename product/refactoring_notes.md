# Refactoring Notes

Open refactoring tasks, ordered by priority. Within a priority level, tasks are listed in the
suggested order of implementation. Each task names the quality goal it serves.

## P1 – Correctness and security

### Remove the request path from the default error response (Security)
- **Problem:** Spring Boot's default error body contains a `path` field that echoes the request
  URI, including client-supplied ids. This affects every error not handled by one of our
  exception handlers (e.g. the `QuestionController` 404, validation errors, unhandled 500s).
- **Proposal:** Provide a custom `ErrorAttributes` bean that drops `path`.

### Clarify the default question type in the seed data (Maintainability)
- **Problem:** `SeedDataInitializer.typeOf(QuestionDto)` maps a missing `type` to `SINGLE_PICK`.
  A silent default hides malformed seed data.
- **Proposal:** Verify why the default exists; either reject a missing type or document the rule.

### Debounce the session search (Performance/UX)
- **Problem:** Every keystroke in the session catalogue search triggers a request. Stale
  responses are already discarded, but the requests are still sent.
- **Proposal:** Add a debounce time to the search input.

## P2 – Structural enablers

### Introduce schema migrations (Maintainability)
- **Problem:** The schema is managed by `spring.jpa.hibernate.ddl-auto=update`, which can neither
  drop tables or columns nor backfill data.
- **Proposal:** Introduce Flyway with a baseline of the current schema.
- **Enables:** All tasks below that change the schema.

### Model the session catalogue as a dedicated entity (Maintainability)
- **Problem:** `QuizSessionController` and `SessionCatalogController` share the `/session`
  resource, so they can interfere with each other (e.g. a shared exception handler, a test
  guarding against colliding routes).
- **Proposal:** Introduce a dedicated session catalogue entity with its own resource.
- **Depends on:** Schema migrations.

### Verify whether the table `quiz_specification` is necessary (Maintainability)
- **Problem:** The table contains only an id.
- **Proposal:** Decide together with the session catalogue entity, since both reshape the
  session model.
- **Depends on:** Schema migrations.

### Store the completion of an attempt explicitly (Maintainability/Performance)
- **Problem:** Whether an attempt is finished is computed on every request, and the rule is
  implemented twice (`QuizAttemptService.getAttempt` and
  `SessionDashboardService.countFinishedAttempts`). The dashboard loads all answers of a session
  just to count finished attempts.
- **Proposal:** Store the completion on the attempt entity once its last answer is submitted.
- **Depends on:** Schema migrations.

## P3 – Domain modelling

### Rename the categories of decision questions to POSITIVE and NEGATIVE (Maintainability)
- **Proposal:** Adapt the naming of the category parameters consistently in API and UI.

### Model the state of decision questions explicitly (Maintainability)
- **Problem:** The state cannot distinguish between "wrong category selected" and "nothing
  selected", which makes the model hard to understand.
- **Proposal:** Introduce an explicit state for each statement.
- **Depends on:** Renaming the categories.

### Make attempts independent of the question type (Maintainability)
- **Problem:** The attempt context knows the type of each question.
- **Proposal:** Reveal the type only when the question itself is fetched, by a context other
  than the attempt context. Requires refactoring in both UI and API.
- **Depends on:** Session catalogue entity and the `quiz_specification` decision.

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
- **Problem:** The exception is mapped in four exception handlers.
- **Depends on:** Session catalogue entity.

### Use English-only test data and fix test names (Maintainability)
- **Problem:** Some API tests still use German test data (e.g. `gibtesnicht`), and
  `getDashboard_when_sesssaveion_not_exists_returns_404` contains a typo.

### Update the README (Maintainability)
- **Problem:** The README is partially stale (mentions Karma / `ng test`; the project uses Jest).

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

### Map client-caused errors to 4xx instead of 500 (Correctness)
- **Problem:** `QuestionIsNotPartOfSpecificationException` and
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
