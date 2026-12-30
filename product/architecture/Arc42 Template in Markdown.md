Introduction and Goals
======================

The tool is intended to run a quizz with multiple anoymous participants (quizzers). During and after the quizzrun the trainer can access statistical data to the quizz (e.g.: correct/wrong answers). This statistical data can be used to evaluate the knowledge / skill state of the quizzers.

Requirements Overview
---------------------

-   The quizzers can join a quiz by scanning a QR Code or clicking on a provided landing URL.
-   The quizzers can navigate through the questions on their own.
-   Whenever a participant submits an answer the evaluation is displayed as response to the participant.
-   The trainer can access statistical data to the quizz during and after the run.

Quality Goals 
-------------

The quality goals for the architecture, in priority order:

| Priority | Quality Goal | Motivation / Scenario |
| -------- | ------------ | --------------------- |
| 1 | **Usability** | The trainer and the quizzers use the app under time pressure during a live session. Joining a quiz and submitting an answer must be simple, self-explanatory, and give immediate visual feedback (e.g. the correct answer is highlighted immediately after submission). |
| 2 | **Operability** | Quizzler is deployed on Render only occasionally, for demonstrations. Setting up a demo must take no manual steps beyond the deployment itself: on its first start against an empty database the API creates the schema and the seed data on its own, and an instance can be thrown away and set up again at any time. Data does not have to outlive a demo. |
| 3 | **Reliability** | Once a session is running, it must behave correctly for its whole duration, even though the infrastructure is not highly available. Whether a submission reaches the API depends on the network and cannot be guaranteed. But an answer the API has confirmed is never lost, and a failed submission is shown to the quizzer as an error, never as an evaluation. A quizzer who reloads the page or loses the connection briefly continues at the same question, the trainer's figures always match the confirmed answers, and a failure shows a clear error instead of a wrong or half-loaded state. Whether the service is up at all (cold starts, no replicas) is outside this goal; see *Operability*. |

Stakeholders
------------

| Role/Name                      | Contact    | Expectations                                                                                                                                  |
| ------------------------------ | ---------- | --------------------------------------------------------------------------------------------------------------------------------------------- |
| Trainer / Andreas Kleinbichler | AndiKleini | *&lt;Wants to evaluate whether all participants share a common understanding of the topics by keeping anonymity.&gt;                          |
| Author                         | ...        | Creates questions that can be used in quizz sessions. Needs a convenient way to edit questions or import those from already existing sources. |
| Quizzer                        | ...        | Attends a wuizz session and wants to learn from answering the questions.                                                                      |
| ...                            | ...        | ...                                                                                                                                           |

Architecture Constraints
========================

Is kept empty.

System Scope and Context
========================

Business Context
----------------

**Business Context**

```mermaid
C4Context
  title Context diagram – Quizzler

  UpdateLayoutConfig($c4ShapeInRow="2", $c4BoundaryInRow="1")

  Person(quizzer, "Quizzer", "Answers quiz questions")
  Person(trainer, "Trainer", "Navigates through a quiz")
  Person(author, "Author", "Creates questions")

  System(quizzler, "Quiz App", "Provides an online quiz for participants")

  Rel(quizzer, quizzler, "Answers questions, receives feedback")
  Rel(author, quizzler, "Creates and maintains quiz")
  Rel(trainer, quizzler, "Navigates through a quiz")
```

Solution Strategy
=================

**Product iterations**

The product is delivered in iterations:

- ***Version 1:***
Quizzers join a quiz session and go through its questions on their own. After each submitted answer, the result is shown to the quizzer immediately. The trainer can see the statistics of a session while it runs and after it has ended. The tool is deployed fresh on demand to support particular sessions.

- ***Version 2:***
Has to be defined.

**Technology stack**
- Java / Spring Boot for the API
- Angular for the frontend (web)
- PostgreSQL as database, schema managed by Flyway
- Testing:
  - UI: Jest with `jest-preset-angular` for component and service tests.
  - API: JUnit 5 with Spring Boot Test. Endpoints are tested end-to-end within the API through `WebTestClient`, collaborators are replaced with Mockito where needed. The tests run on H2 in PostgreSQL mode and apply the same Flyway migrations as production.
  - There are no browser-based end-to-end tests. The harness pages (see below) are used instead to check UI states manually.

**Approaches to the quality goals**

| Quality goal | Approach | Details |
| ------------ | -------- | ------- |
| Usability | **Harness pages in the UI.** Every presentational component and trainer view has a development page under `/harness/*` that renders it with fixed data or a stub service. Every UI state (unanswered, evaluated, empty list, error, …) can be seen and reviewed in the browser without a backend or prepared data. | Building Block View, *quizzler-ui* |
| Usability | **Immediate feedback.** The answer is evaluated on submission, and the question component highlights the solution in the same step. | Runtime View, Scenario 2 |
| Operability | **Demo deployments on Render.** Quizzler is deployed only occasionally, for demonstrations, on Render's free tier: the UI as a static site, the API as a Docker web service, and a Render PostgreSQL database. An instance can be set up and thrown away at any time; data does not outlive a demo. Known limits of the free tier are accepted: cold starts after 15 minutes without traffic, and databases that expire after 30 days. | Deployment View; `product/review-api-render-2026-08-16.md` |
| Operability | **Self-provisioning database.** On its first start against an empty database, the API creates the schema with Flyway and inserts the seed data with `SeedDataInitializer`. A demo needs no manual SQL. | ADR on Flyway |
| Reliability | **Derived state instead of stored state.** The progress of an attempt is derived from its answers, and the position in the quiz is carried by the URL. Nothing can drift apart, and a reload resumes where the quizzer left off. | Design Decisions (progress of an attempt); Building Block View, *quizzler-ui* |
| Reliability | **Fail fast and explicitly.** Domain exceptions are mapped to fixed HTTP status codes, and the UI shows the error page for every failed call, including a failed submission. At startup, Flyway with `ddl-auto=validate` and the seed data validation stop the API instead of letting it run on an inconsistent schema or invalid questions. | ADR on Flyway; `QuizAttemptExceptionHandler`, `QuizSessionExceptionHandler` |

Building Block View
===================

The system is one self-contained web application (*quizzler*) with an Angular
frontend and a Spring Boot backend API, collaborating over synchronous REST
calls.

Level 1 — Whitebox Overall System
---------------------------------

The application building blocks and the database they persist to. How the
PostgreSQL instance is run is described in the Deployment View.

```mermaid
flowchart TB
  subgraph fe["Frontend (Angular)"]
    qui["quizzler-ui"]
  end

  subgraph be["Backend API"]
    qapi["quizzler-api<br/>Spring Boot / Java"]
  end

  subgraph pers["Persistence"]
    qdb[("quizzler-db<br/>PostgreSQL")]
  end

  qui -->|REST| qapi
  qapi -->|"JDBC / JPA<br/>schema by Flyway"| qdb

  classDef ui fill:#e0f2fe,stroke:#0284c7,color:#0c4a6e;
  classDef api fill:#ede9fe,stroke:#7c3aed,color:#4c1d95;
  classDef db fill:#f1f5f9,stroke:#64748b,color:#334155;
  class qui ui;
  class qapi api;
  class qdb db;
```

| Building block | Responsibility |
| -------------- | -------------- |
| **quizzler-ui** | Angular SPA for participants/moderator: join a quiz, answer single-pick questions, see results. Talks to `quizzler-api` over REST. |
| **quizzler-api** | Core domain backend: questions, quiz sessions, attempts and answers. |
| **quizzler-db** | PostgreSQL database holding the questions, quiz sessions, attempts and answers. Accessed only by `quizzler-api`. Its schema is owned by the API's Flyway migrations. |

Level 2 — Internal Structure of the Building Blocks
---------------------------------------------------

### quizzler-ui (Angular)

Standalone-component application (no NgModules). All wiring is done in
`app.config.ts`; navigation between the steps of a quiz session is expressed
as routes, so the URL is the single source of truth for "where am I in the
quiz" (`sessionId` / `attemptId` / `questionId`).

Four kinds of building blocks:

- **Routed components** — the quizzer flow (one component per step of a quiz
  session) and the trainer views (session catalogue, invitation, dashboard).
- **Presentational components** — never routed to directly. The question
  components (`SinglepickComponent`, `MultipickComponent`, `DecisionComponent`)
  share one contract, `QuestionComponent`, and its base class
  `QuestionComponentBase`; the attempt step picks one by the question type.
  `DecisionButtonComponent` and `DashboardQuestionComponent` are parts of a
  question component and of the dashboard.
- **Services** — root-provided, stateless HTTP facades over `quizzler-api`;
  they map the JSON payloads onto the plain data classes in `entities/`.
- **Harnesses** — development pages under `/harness/*` that render one component
  with fixed data or with a stub service, so that it can be exercised without a
  backend.

```mermaid
flowchart TB
  subgraph boot["Bootstrap"]
    main["main.ts"]
    cfg["app.config.ts<br/>provideRouter · provideHttpClient"]
    rts["app.routes.ts"]
  end

  app["AppComponent<br/><i>quizzler-app-root</i><br/>&lt;router-outlet&gt;"]

  subgraph quizzer["Routed — quizzer flow"]
    direction TB
    sess["QuizSessionComponent<br/><i>/quiz-session/:sessionId</i>"]
    step["QuizAttemptStepComponent<br/><i>…/attempt/:attemptId/question/:questionId</i>"]
    fin["QuizAttemptStepFinalComponent<br/><i>…/attempt/:attemptId</i>"]
  end

  subgraph trainer["Routed — trainer views"]
    direction TB
    cat["SessionCatalogueComponent<br/><i>/session-catalogue</i>"]
    inv["SessionStartInviteComponent<br/><i>/session-start-invite/:sessionId</i>"]
    dash["SessionDashboardComponent<br/><i>/dashboard/:sessionId</i>"]
  end

  err["ErrorComponent<br/><i>/error</i>"]
  tar["TrainerAccessRequiredComponent<br/><i>/trainer-access-required</i>"]

  subgraph access["trainer-access/"]
    direction TB
    guard["trainerAccessGuard"]
    icpt["trainerAccessInterceptor"]
  end

  subgraph qc["Question components"]
    direction TB
    base["QuestionComponentBase<br/><i>question/questioncomponent.ts</i>"]
    sp["SinglepickComponent"]
    mp["MultipickComponent"]
    dec["DecisionComponent"]
  end
  decb["DecisionButtonComponent"]
  dq["DashboardQuestionComponent"]
  spin["LoadingSpinnerComponent<br/>(standalone, currently unused)"]

  harn["Harness…Component × 7<br/><i>/harness/*</i><br/>stub data · stub services"]

  subgraph svc["services/ — providedIn: 'root'"]
    direction TB
    ss["SessionService"]
    qas["QuizAttemptService"]
    qs["QuestionService"]
    scs["SessionCatalogueService"]
    sds["SessionDashboardService"]
    tas["TrainerAccessService"]
  end

  ent["entities/<br/>QuizSession · QuizAttempt · Answer · QuestionAnswer<br/>Question (SinglePick · MultiPick · Decision)<br/>SessionPage · SessionListItem · SessionDashboard · DashboardQuestionPage"]
  http["HttpClient"]
  api(["quizzler-api (REST)"])

  main --> cfg --> app
  cfg -.-> rts
  rts -.->|activates| quizzer & err & tar & harn
  rts -.->|activates| guard -.->|"with access"| trainer
  guard -.->|"without access"| tar
  app --> quizzer & trainer

  step -->|"@switch on question type"| sp & mp & dec
  sp & mp & dec -.->|extends| base
  dec -->|"one per statement"| decb
  dash -->|"one per question"| dq
  cat -->|"statistics · invite"| dash & inv

  harn -.->|wraps| qc & trainer

  sess -->|"getSessionById · createAttempt"| ss & qas
  step -->|"getAttempt · submitAnswer"| qas
  sp & mp & dec -->|"get…QuestionById"| qs
  cat & inv -->|"getSessions · getSession"| scs
  dash -->|"getDashboard · getQuestions"| sds

  guard -->|"hasAccess"| tas

  ss & qas & qs & scs & sds & tas --> http -->|"through"| icpt --> api
  icpt -.->|"on 401"| tar
  svc -.->|"maps to"| ent

  classDef comp fill:#e0f2fe,stroke:#0284c7,color:#0c4a6e;
  classDef service fill:#ede9fe,stroke:#7c3aed,color:#4c1d95;
  classDef ext fill:#f1f5f9,stroke:#64748b,color:#334155;
  classDef unused fill:#f8fafc,stroke:#cbd5e1,color:#94a3b8,stroke-dasharray: 4 3;
  class app,sess,step,fin,cat,inv,dash,err,tar,base,sp,mp,dec,decb,dq comp;
  class ss,qas,qs,scs,sds,tas,guard,icpt service;
  class http,api,ent,main,cfg,rts ext;
  class spin,harn unused;
```

| Building block | Responsibility |
| -------------- | -------------- |
| `AppComponent` | Application shell; hosts the `<router-outlet>`. Holds no quiz state. |
| `QuizSessionComponent` | Landing page for a session. Loads the session (`SessionService`), renders "not found" for the default session, and on *Start Quiz* creates an attempt (`QuizAttemptService`) and navigates to the first question. |
| `QuizAttemptStepComponent` | **Controller of one quiz step.** Owns the answer state (`selectedAnswer`, `correctAnswer`, `isCorrect`, `isSubmitEnabled`), the question sequence of the attempt, the unified *Submit / Next* button and all navigation (next question or final step). Renders the question component matching the type of the current question. |
| `QuestionComponentBase` | Contract (`QuestionComponent`) and base class of the question components. Holds everything that does not depend on the question type, including setting `isCorrect` once the solution arrives. |
| `SinglepickComponent` | Renders a single-pick question and captures the one selected option via a Reactive Form. |
| `MultipickComponent` | Renders a multi-pick question. Submittable once as many options are selected as the question asks for; further options are locked until one is deselected. |
| `DecisionComponent` | Renders a decision question: every statement is assigned to one of the two categories via a `DecisionButtonComponent`. |
| `DecisionButtonComponent` | The two category buttons of one statement; reports the chosen category to `DecisionComponent`. |
| `QuizAttemptStepFinalComponent` | Completion page of an attempt; purely presentational, reads its ids from the route. |
| `SessionCatalogueComponent` | The trainer's list of all sessions (REQ_7): debounced search over all sessions, loaded slice by slice while scrolling; links each session to its dashboard and its invitation. |
| `SessionStartInviteComponent` | Shows one session to the room (REQ_9): its start address as a QR code and as text to copy. Displays nothing else. |
| `SessionDashboardComponent` | Trainer dashboard of a session (REQ_5): the attempt figures and the questions with their answer figures, loaded slice by slice while scrolling. Discloses the solutions, so it is guarded and the API requires trainer access (REQ_8). |
| `DashboardQuestionComponent` | One question of the dashboard: title, type, answer figures and the per-option figures behind an accordion. |
| `ErrorComponent` | Generic error page; every failing service call routes here, except a 401, which leads to `TrainerAccessRequiredComponent`. |
| `TrainerAccessRequiredComponent` | Shown instead of a trainer view when the caller has no trainer access (REQ_8). Appears under the address of the requested view, so a reload opens it once the cookie is set. |
| `trainer-access/` | `trainerAccessGuard` asks the API for trainer access before a trainer view opens. `trainerAccessInterceptor` lets the browser send the trainer cookie to the API and shows the page about missing access when an open view gets a 401. |
| `LoadingSpinnerComponent` | Standalone spinner, not referenced by any template yet (the session page renders a plain "Loading…" text instead). |
| `Harness…Component` | Development pages under `/harness/*`, one per presentational component or trainer view. They provide fixed data or replace the service with a stub, so the component can be exercised without a backend. |
| `services/` | Thin HTTP facades (`SessionService`, `QuizAttemptService`, `QuestionService`, `SessionCatalogueService`, `SessionDashboardService`, `TrainerAccessService`), root-provided and stateless. |
| `entities/` | Plain data classes shared as HTTP response types and view models. `QuestionAnswer` and its subclasses hold the type-specific rules of an answer (size, comparison). |

**Communication between attempt step and question component**

The contract is defined once by `QuestionComponent` and mixes two mechanisms:

| Direction | Mechanism | Members |
| --------- | --------- | ------- |
| Parent → child | `input()` (read-only) | `questionId`, `correctAnswer` |
| Child → parent | `output()` | `isSubmitEnabled` |
| Child → parent | **shared `WritableSignal` passed as input** | `selectedAnswer`, `isCorrect` |

Passing writable signals down (instead of a second `output()`) lets the child
push the current selection and the correctness verdict into the parent's state
without an event round-trip, at the price of the child writing into state it
does not own. This is the one place in the frontend where the
"data down / events up" rule is broken. The contract was generalised for
multi-pick and decision questions via `QuestionAnswer`, but the mechanism was
kept.

### quizzler-api (`com.quizzler.api`)

Spring Boot application divided into the two bounded contexts **questions** and
**session** (see the corresponding ADR in *Design Decisions*). Each context is
layered internally (controller → service → repository → domain) and maps to its
own DTOs. *session* reaches *questions* only through the published interface
`questions.api`, translated by its own anti-corruption layer `session.acl`.
`bootstrap` and `config` belong to neither context.

Questions and sessions are created by importing sessions as JSON, either uploaded
by a trainer (`POST /session`, REQ_11) or read from the seed files by
`SeedDataInitializer`. Both take the same path through `SessionCatalogService`.

```mermaid
flowchart TB
  subgraph questions["questions — the question catalogue"]
    direction TB
    q_ctl["controller/<br/>QuestionController<br/><i>GET /question/{id}</i>"]
    q_svc["service/<br/>QuestionService · QuestionQueryService<br/>QuestionCommandService"]
    q_api["api/ — published interface<br/>QuestionQueries · QuestionView · OptionView · QuestionType<br/>QuestionCommands · NewQuestion"]
    q_repo["repository/<br/>QuestionRepository"]
    q_dom["domain/<br/>Question (SINGLE_TABLE): SinglePick · MultiPick · Decision<br/>QuestionOption · OptionState · QuestionFactory"]
    q_dto["dto/<br/>SinglePick · MultiPick · Decision QuestionDto"]
  end

  subgraph session["session — sessions, attempts, answers, dashboard"]
    direction TB
    s_ctl["controller/<br/>QuizSessionController <i>/session</i><br/>QuizAttemptController <i>/session/{id}/attempt</i><br/>SessionDashboardController <i>/session/{id}/dashboard</i><br/>one exception handler per controller"]
    s_svc["service/<br/>SessionCatalogService · QuizAttemptService<br/>AnswerService · SessionDashboardService<br/>domain exceptions"]
    s_repo["repository/<br/>QuizSession · QuizAttempt · Answer Repository"]
    s_dom["domain/<br/>QuizSession · QuizAttempt · Answer"]
    s_q["domain/question/<br/>QuestionLookup · QuestionRegistry (ports)<br/>SessionQuestion · QuestionDefinition<br/>SessionOption · Solution · QuestionKind"]
    s_acl["acl/<br/>QuestionsTranslator"]
    s_dto["dto/"]
  end

  boot["bootstrap/<br/>SeedDataInitializer"]
  cfg["config/<br/>WebConfig (CORS) · JacksonConfig<br/>ErrorAttributesConfig<br/>TrainerAccessInterceptor · TrainerAccess<br/>PublicEndpoint<br/>TrainerAccessController <i>GET /trainer-access</i>"]
  db[("PostgreSQL<br/>schema by Flyway")]

  q_ctl --> q_svc --> q_repo --> q_dom
  q_svc -.->|implements| q_api
  q_ctl -.-> q_dto

  s_ctl --> s_svc --> s_repo --> s_dom
  s_svc --> s_q
  s_acl -.->|implements| s_q
  s_acl -->|uses| q_api
  s_ctl -.-> s_dto

  boot -->|"imports the seed files"| s_svc
  q_repo & s_repo --> db

  classDef ctx fill:#e0f2fe,stroke:#0284c7,color:#0c4a6e;
  classDef port fill:#ede9fe,stroke:#7c3aed,color:#4c1d95;
  classDef ext fill:#f1f5f9,stroke:#64748b,color:#334155;
  class q_ctl,q_svc,q_repo,q_dom,q_dto,s_ctl,s_svc,s_repo,s_dom,s_dto ctx;
  class q_api,s_q,s_acl port;
  class boot,cfg,db ext;
```

| Component | Responsibility |
| --------- | -------------- |
| `questions.controller` | `GET /question/{id}`: serves one question of any type to the question components of the UI. |
| `questions.service` | `QuestionService` loads a question and maps it to its DTO. `QuestionQueryService` and `QuestionCommandService` implement the published interface for other contexts. |
| `questions.api` | Published interface of *questions*: `QuestionQueries` with the read models `QuestionView` / `OptionView`, and `QuestionCommands`, which stores a `NewQuestion` unless one with the same content exists. The only part of *questions* that another context may use. |
| `questions.domain` | JPA entities. `Question` is abstract with `SINGLE_TABLE` inheritance and the discriminator `type` (`SINGLE_PICK`, `MULTI_PICK`, `DECISION`). The solution is stored per option as `OptionState`. `QuestionFactory` creates questions from a `NewQuestion`, enforces the rules of each type and assigns the content key. |
| `questions.dto` | Wire format of a question. The options carry only id and text, never their state, so the solution never reaches the client before the answer is submitted. |
| `session.controller` | `QuizSessionController` (list, single session and import of sessions), `QuizAttemptController` (attempts and answer submission), `SessionDashboardController` (trainer dashboard, trainers only). The endpoints of the quiz flow are marked with `@PublicEndpoint`, all others require trainer access. Each has its own exception handler that maps the domain exceptions to fixed HTTP status codes. |
| `session.service` | `SessionCatalogService` reads and imports sessions, `QuizAttemptService` creates and reads attempts, `AnswerService` evaluates and stores a submitted answer, `SessionDashboardService` owns the counting rules of REQ_5 (latest answer per attempt, all-or-nothing correctness, per-option picks). The services throw domain exceptions and know no HTTP status codes. |
| `session.domain` | JPA entities `QuizSession`, `QuizAttempt`, `Answer`. Questions are referenced by id only. |
| `session.domain.question` | *session*'s own view of a question: the ports `QuestionLookup` (reading) and `QuestionRegistry` (creating) and the value types `SessionQuestion`, `QuestionDefinition`, `SessionOption`, `Solution`, `QuestionKind`. |
| `session.acl` | `QuestionsTranslator` implements `QuestionLookup` and `QuestionRegistry` on top of `questions.api`. It is the only class of *session* that knows *questions*. |
| `session.dto` | Wire format of sessions, attempts, answers and the dashboard. `AnswerDto` returns the correct options only after a submission. The `Dashboard*` types carry the solution on purpose and are served only by the trainer dashboard. |
| `config/` | `WebConfig` (CORS), `ErrorAttributesConfig`, which removes the request path from default error responses, and `JacksonConfig`, which lets the import of sessions reject unknown properties. The trainer access control (REQ_8): `TrainerAccessInterceptor` answers 401 unless the handler method is a `@PublicEndpoint` or `TrainerAccess` finds the secret in the cookie. `TrainerAccessController` serves `GET /trainer-access` for the routing guard of the UI. |
| `bootstrap/` | `SeedDataInitializer` imports the seed files on startup, the same way as an uploaded file. It skips sessions that already exist, so that a restart does not undo an upload, and refuses invalid seed data. |

### quizzler-db (PostgreSQL schema)

Refines the level 1 building block *quizzler-db*. The schema belongs to
`quizzler-api`: no other building block reads or writes it. The deployment of
the PostgreSQL instance is described in the Deployment View.

The schema is managed by Flyway: versioned SQL migrations in
`api/quizzler/src/main/resources/db/migration` are applied on every start of the
API, and Hibernate only validates the entities against the result
(`spring.jpa.hibernate.ddl-auto=validate`, see the ADR on Flyway in *Design
Decisions*). The migrations are the source of truth, and Hibernate checks that
the entities match them. Flyway's own bookkeeping table `flyway_schema_history`
is not shown below.

```mermaid
erDiagram
  quiz_session                  ||--o{ quiz_session_question      : "lists"
  quiz_session                  ||--o{ quiz_attempt               : "is played as"
  quiz_attempt                  ||--o{ answer                     : "collects"
  answer                        ||--o{ answer_selected_option     : "holds"
  question                      ||--o{ question_option            : "offers"

  quiz_session_question         }o..|| question                   : "references (no FK)"
  answer                        }o..|| question                   : "answers (no FK)"
  answer_selected_option        }o..|| question_option            : "references (no FK)"

  quiz_session_question {
    bigint  quiz_session_id PK, FK "owner"
    integer position        PK     "0-based order of the question in the session"
    bigint  question_id            "soft reference to question.id"
  }

  question {
    bigint  id                PK
    varchar type              "discriminator: SINGLE_PICK | MULTI_PICK | DECISION"
    varchar title             "not null"
    varchar text              "not null, len 2000"
    varchar positive_category "DECISION only: label of the category of the CORRECT options"
    varchar negative_category "DECISION only: label of the category of all other options"
    varchar content_key    UK "SHA-256 of the content; null if stored before V3"
  }

  question_option {
    bigint   id          PK
    bigint   question_id FK "not null"
    varchar  text        "not null, len 1000"
    smallint state       "0 = INCORRECT, 1 = CORRECT"
  }

  quiz_session {
    bigint  id        PK
    varchar public_id UK "id used in URLs and by the API"
    varchar name      UK "not null, shown to the trainer and the quizzers"
  }

  quiz_attempt {
    bigint  id              PK
    varchar public_id       UK "id used in URLs and by the API"
    bigint  quiz_session_id FK "not null"
  }

  answer {
    bigint    id              PK
    bigint    quiz_attempt_id FK "not null"
    bigint    question_id     "soft reference to question.id"
    timestamp submitted_at    "not null"
  }

  answer_selected_option {
    bigint answer_id PK, FK "owner"
    bigint option_id PK     "soft reference to question_option.id"
  }
```

| Table | Purpose |
| ----- | ------- |
| `question` | All question types in one table (`SINGLE_TABLE` inheritance); `type` is the discriminator. The only subtype-specific columns are the two category labels of a decision question, null for every other type. |
| `question_option` | The options of a question. `state` carries the correctness — it is stored as an explicit numeric code so further states can be added without reinterpreting existing rows. |
| `quiz_session` | A quiz handed out to participants under a `public_id`, with its unique name. Created and replaced by importing a session file. |
| `quiz_session_question` | Collection table of the session: which questions, in which order; `position` fixes the order. |
| `quiz_attempt` | One participant's run through a session, addressed by its own `public_id`. |
| `answer` | One submission for one question of an attempt, with its timestamp. |
| `answer_selected_option` | The options selected in that submission. |

**Two ids per session and attempt.** `quiz_session` and `quiz_attempt` carry a
technical `id` and an externally visible `public_id`. Only the `public_id`
appears in URLs and in the API, so the sequential primary keys are never
exposed and cannot be enumerated by guessing.

**Soft references.** Three references are plain `bigint` columns without a
foreign key constraint: `quiz_session_question.question_id`,
`answer.question_id` and `answer_selected_option.option_id`. They are modelled
as values, not as associations, which decouples an answered attempt from the
question catalogue — but the database does not protect them, so deleting a
question or an option leaves dangling references in past attempts, and nothing
enforces that a submitted option actually belongs to the answered question.

**Answers are append-only.** There is no uniqueness on
(`quiz_attempt_id`, `question_id`); every submission inserts a new `answer` row.
Re-answering a question therefore produces a second row rather than an update,
and any evaluation over an attempt has to pick the relevant one (today the
client never resubmits, so this is latent).

**Adding a question type** normally costs no schema change — a new
`@DiscriminatorValue` reuses `question` and `question_option`. It only does when
the type carries its own data, and then the columns are added to `question` and
stay null for the other types (see *Design Decisions*): `DECISION` is the first
such type, with `positive_category` and `negative_category`. Which category an
option belongs to needs no new column either — it is `question_option.state`.

Runtime View 
============

Scenarios
---------

### Scenario 1 — Quiz run (trainer and attendees)

The end-to-end flow of a quiz in a training: the trainer publishes a session,
the attendees work through it in their own attempts, and the trainer follows
the results. There is no explicit "start" of a session. A session can be
answered as soon as it exists. Publishing only hands out its address, and
every attendee starts an attempt of their own. Error paths (unknown session,
failed call) all lead to the error page and are left out.

```mermaid
flowchart TB
  subgraph trainer["Trainer"]
    direction TB
    t_start((" ")) --> t_cat["Open session catalogue<br/>/session-catalogue"]
    t_cat --> t_pick["Search and pick a session"]
    t_pick --> t_pub["Veröffentlichen<br/>/session-start-invite/:sessionId"]
    t_pub --> t_qr["Show QR code and link<br/>(built in the browser,<br/>no API call)"]
    t_qr --> t_dash["Open statistics<br/>/dashboard/:sessionId"]
    t_dash --> t_view["Read started / finished attempts<br/>and picks per question<br/>(scroll loads more questions)"]
    t_view --> t_more{"Attendees<br/>still answering?"}
    t_more -->|yes| t_reload["Reload dashboard"] --> t_view
    t_more -->|no| t_end(((" ")))
  end

  subgraph attendee["Attendee (one per device, in parallel)"]
    direction TB
    a_open["Scan QR code / open link<br/>/quiz-session/:sessionId"]
    a_open --> a_start["Start Quiz"]
    a_start --> a_q["Show question<br/>…/attempt/:attemptId/question/:questionId"]
    a_q --> a_sel["Select option(s)"]
    a_sel --> a_sub["Submit"]
    a_sub --> a_fb["See own answer evaluated,<br/>solution highlighted"]
    a_fb --> a_next{"Further question<br/>in attempt?"}
    a_next -->|yes: Next| a_q
    a_next -->|no| a_done["Congratulations page<br/>…/attempt/:attemptId"]
    a_done --> a_end(((" ")))
  end

  subgraph api["quizzler-api"]
    direction TB
    s_list["List sessions, paged and filtered<br/>GET /session?search&page&size"]
    s_sess["Read session<br/>(label, question count; 404 if unknown)<br/>GET /session/{s}"]
    s_att["Create attempt with<br/>the session's question list<br/>POST /session/{s}/attempt"]
    s_aget["Read attempt<br/>(question list)<br/>GET /session/{s}/attempt/{a}"]
    s_qget["Read question<br/>(without solution)<br/>GET /question/{id}"]
    s_ans["Evaluate and store answer,<br/>return solution<br/>POST /session/{s}/attempt/{a}/answer"]
    s_dash["Aggregate attempts and answers<br/>GET /session/{s}/dashboard"]
    s_dq["Picks per question, paged<br/>GET /session/{s}/dashboard/questions?page"]
  end

  t_cat <--> s_list
  t_pub <--> s_sess
  t_qr -. "QR code / link" .-> a_open
  a_open <--> s_sess
  a_start --> s_att --> a_q
  a_q <--> s_aget
  a_q <--> s_qget
  a_sub --> s_ans --> a_fb
  s_ans -. "stored answers" .-> s_dash
  s_ans -. "stored answers" .-> s_dq
  t_dash <--> s_dash
  t_view <--> s_dq

  classDef tr fill:#ede9fe,stroke:#7c3aed,color:#4c1d95;
  classDef at fill:#e0f2fe,stroke:#0284c7,color:#0c4a6e;
  classDef sys fill:#f1f5f9,stroke:#64748b,color:#334155;
  class t_cat,t_pick,t_pub,t_qr,t_dash,t_view,t_reload tr;
  class a_open,a_start,a_q,a_sel,a_sub,a_fb,a_done at;
  class s_list,s_sess,s_att,s_aget,s_qget,s_ans,s_dash,s_dq sys;
```

Notes on the flow:

- The attempt is the unit of an attendee's run. Its progress is derived from
  its answers, and the URL carries the position, so a reload resumes the
  current question.
- The dashboard counts the latest answer per attempt and question. It is
  read on demand, so the trainer sees new answers after a reload.
- Scenario 2 zooms into the steps *Show question → Submit → Next* of the
  attendee.

### Scenario 2 — Answering a question (QuizAttemptStepComponent ↔ question component)

Architecturally the most relevant frontend scenario: it shows the split of
responsibilities between the *step controller* (state, submission, navigation)
and the *question component* (rendering, selection, validity), and how the two
signal-based directions of the contract are used. The step does not know the
question types: it picks the component by the `type` of the question's
`QuestionDescriptor` (`quizzler-singlepick`, `quizzler-multipick`,
`quizzler-decision`), and all three share the contract `QuestionComponent` in
`QuestionComponentBase`. The diagram uses a single-pick question as the
example.

```mermaid
sequenceDiagram
    autonumber
    actor U as Participant
    participant R as Router
    participant Step as QuizAttemptStepComponent
    participant SP as SinglepickComponent<br/>(QuestionComponentBase)
    participant QAS as QuizAttemptService
    participant QS as QuestionService
    participant API as quizzler-api

    Note over R,Step: activation of …/attempt/:attemptId/question/:questionId

    R->>Step: activate (route params)
    activate Step
    Step->>QAS: getAttempt(sessionId, attemptId)
    QAS->>API: GET /session/{s}/attempt/{a}
    API-->>QAS: QuizAttemptDto (questions: id + type)
    QAS-->>Step: QuizAttempt
    Step->>Step: questions.set(attempt.questions)
    Step->>Step: currentQuestionType() → SINGLE_PICK
    Note over Step: @switch picks the question component by type

    Step->>SP: render [questionId] [correctAnswer] [selectedAnswer]<br/>[isCorrect] (isSubmitEnabled)
    activate SP
    SP->>QS: getSinglePickQuestionById(questionId)
    QS->>API: GET /question/{id}
    API-->>QS: SinglePickQuestionDto (options: id + text only)
    QS-->>SP: SinglePickQuestion
    SP-->>U: render title, text, options

    U->>SP: select option
    SP->>Step: selectedAnswer().set(new SinglePickAnswer(id))
    Note right of SP: written through the shared WritableSignal
    SP->>Step: isSubmitEnabled.emit(true)
    Note right of SP: form status VALID
    Step-->>U: enable "Submit" button
    deactivate SP

    U->>Step: click "Submit"
    Step->>QAS: submitAnswer(sessionId, attemptId, questionId,<br/>selectedAnswer().toOptionIds())
    QAS->>API: POST /session/{s}/attempt/{a}/answer
    API-->>QAS: AnswerDto (incl. correctOptionIds)
    QAS-->>Step: Answer
    Step->>Step: correctAnswer.set(answerOf(type, correctOptionIds))

    activate SP
    Step->>SP: [correctAnswer] changed
    SP->>SP: isEvaluated() → true
    SP->>Step: isCorrect().set(correctAnswer.equals(selectedAnswer()))
    Note right of SP: effect in QuestionComponentBase
    SP-->>U: highlight correct/false, disable inputs
    deactivate SP
    Step-->>U: button becomes "✓ Next" / "✗ Next"

    U->>Step: click "Next"
    alt further question in attempt
        Step->>Step: questionId.set(nextQuestionId)
        Step->>Step: reset correctAnswer, isSubmitEnabled,<br/>isCorrect, selectedAnswer (noAnswer)
        Step->>R: navigate(…/question/{next})
        Note over Step,SP: the step instance is reused —<br/>the questionId signal, not ngOnInit,<br/>drives the next question
        alt same question type
            Step->>SP: [questionId] changed → reload question
        else other question type
            Step->>Step: @switch replaces the question component
        end
    else no further question
        Step->>R: navigate(…/attempt/{attemptId})
        Note right of R: QuizAttemptStepFinalComponent
    end
    deactivate Step
```

**Notes on the scenario**

- The solution never reaches the client before submission: `GET /question/{id}`
  returns options with id and text only; the correct options
  (`correctOptionIds`) are only part of the answer response.
- Answers are type-specific value objects (`SinglePickAnswer`,
  `MultiPickAnswer`, `DecisionAnswer`, `noAnswer`). They convert to option ids
  for the submission (`toOptionIds()`) and decide correctness themselves
  (`equals`), so the step and `QuestionComponentBase` stay type-agnostic.
- Every failing service call is handled identically (`catchError` → log →
  navigate to `/error`), so there is no partial-failure UI in this iteration.
- The question reload after *Next* is driven by
  `toObservable(questionId) → switchMap(...)` in the question component, not
  by component re-creation — Angular reuses the routed step instance when only
  a route parameter changes.
- If the next question has the same type, the question component is reused
  and its form keeps its previous value across the step change, so the
  *Submit* button stays disabled until the participant makes a new selection
  (the form status only re-emits on change). This works, but it is an implicit
  dependency between the parent's state reset and the child's form state. If
  the type changes, the `@switch` creates a new component with a fresh form.

Deployment View 
===============

Infrastructure Level 1 
----------------------

**Environment: Render (demo deployment)**

TODO: Describe the Render deployment: the UI as a static site, the API as a
Docker web service and a Render PostgreSQL database (see *Operability* in the
Solution Strategy and `product/review-api-render-2026-08-16.md`).

**Environment: Docker Compose (local whole-system bring-up)**

Defined in the top-level `docker-compose.yml`. The entire system — the Angular
frontend, the backend API and its PostgreSQL database — runs as containers on a
single Docker bridge network. Every container is published on `localhost` so the
hard-coded `localhost` URLs baked into the Angular bundle resolve unchanged. This
is the local whole-system setup.

```mermaid
flowchart TB
    browser["Web browser<br/>hard-coded localhost URLs"]
    tools["Management tools<br/>psql &middot; DBeaver"]

    subgraph host["Developer host &mdash; localhost (published ports)"]
        h4200["TCP :4200"]
        h8080["TCP :8080"]
        h5432["TCP :5432"]
    end

    subgraph net["Docker Compose bridge network"]
        direction TB
        subgraph fe["Frontend &middot; nginx :80"]
            qui["quizzler-ui-dc"]
        end
        subgraph be["Backend API container"]
            qapi["quizzler-api-dc<br/>Spring Boot :8080"]
        end
        subgraph inf["Infrastructure containers"]
            qdb[("quizzler-db-dc<br/>postgres:16 &middot; :5432<br/>vol quizzler-db-data")]
        end
    end

    browser --> h4200 --> qui
    browser --> h8080 --> qapi
    tools --> h5432 --> qdb

    qapi -->|JDBC| qdb

    classDef infra fill:#eef2ff,stroke:#8899cc;
    classDef app fill:#eefaee,stroke:#88aa88;
    class qdb infra;
    class qui,qapi app;
```

Legend: all edges are synchronous (HTTP/JDBC). In-container east-west calls use
the compose service names as DNS (e.g. `quizzler-db`); the host ports are only
for the browser and management tooling.

Motivation

:   A single `docker compose up` brings the whole system online on one machine
    with no Kubernetes. Because every container is host-published, the browser
    reaches the UI/API on its fixed `localhost` port and no code changes are
    needed. `depends_on` with `condition: service_healthy` (backed by the
    Postgres `pg_isready` healthcheck) gates the API so it only starts once its
    database is ready.

Quality and/or Performance Features

:   Each service runs as a **single** container (no replicas). A named
    **volume** persists the database across restarts, and `quizzler-api`'s
    idempotent `SeedDataInitializer` seeds `quizzler-db` on first healthy
    startup. `TRAINER_SECRET` activates the trainer access control of
    `quizzler-api`. It is empty by default, which leaves every endpoint open.

Mapping of Building Blocks to Infrastructure

:   | Building block | Container | Image / build context | Host&rarr;container port | Volume |
    |----------------|-----------|-----------------------|--------------------------|--------|
    | quizzler-ui   | quizzler-ui-dc   | build `./ui/quizzler` (nginx)      | 4200&rarr;80   | — |
    | quizzler-api  | quizzler-api-dc  | build `./api/quizzler` (Spring Boot) | 8080&rarr;8080 | — |
    | quizzler-db   | quizzler-db-dc   | `postgres:16-alpine`               | 5432&rarr;5432 | quizzler-db-data |

Infrastructure Level 2 
----------------------

Is kept empty.

Cross-cutting Concepts 
======================

**Basic Architecture**

Follows the principle of clean architecture.
Having separate packages for bounded contexts representing the core business logic.
Implementing concrete use cases in separate packages.
The direction of dependency is use cases -> entities.

**Bounded Contexts**

`quizzler-api` is divided into two bounded contexts, **questions** and **session** (see the corresponding ADR in *Design Decisions*). Each context owns its model, its tables and its ubiquitous language. A term means exactly what its context defines for it.

```mermaid
flowchart LR
  subgraph q["Bounded context: questions (upstream)"]
    direction TB
    qm["Question (SinglePick · MultiPick · Decision)<br/>QuestionOption · OptionState · QuestionType"]
  end

  subgraph s["Bounded context: session (downstream)"]
    direction TB
    sm["QuizSpecification · QuizSession<br/>QuizAttempt · Answer"]
  end

  s -->|"references questions and options by id only<br/>reads question data and solution"| q

  classDef ctx fill:#ede9fe,stroke:#7c3aed,color:#4c1d95;
  class qm,sm ctx;
```

***Bounded context questions***

*Responsibility.* The catalogue of questions: what is asked, which options are offered and which of them form the solution. The context knows nothing about sessions, attempts or answers.

*Ubiquitous language.*

| Term          | Meaning                                                                                                                                                                             |
| ------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Question      | A title and a text, offered with its options. Has exactly one question type.                                                                                                        |
| Question type | `SINGLE_PICK`, `MULTI_PICK` or `DECISION`. Decides how many options may be picked and how the options are presented.                                                                |
| Option        | One answer text offered by a question.                                                                                                                                              |
| Option state  | `CORRECT` or `INCORRECT`; stored as an explicit numeric code.                                                                                                                       |
| Solution      | The set of options of a question that are in state `CORRECT`.                                                                                                                       |
| Category      | `DECISION` only: the two labels a decision question names. The positive category holds the `CORRECT` options and is presented first; the negative category holds all other options. |

*Model.* `Question` is the aggregate root with the subtypes `SinglePickQuestion`, `MultiPickQuestion` and `DecisionQuestion`, and owns its `QuestionOption`s (they are stored and removed together with it). Tables: `question`, `question_option`.

***Bounded context session***

*Responsibility.* Handing questions out to quizzers and reporting what happened: which questions a quiz consists of, the session that publishes it under a link, the quizzers' attempts and answers, and the trainer's views of all this (session catalogue, invitation, dashboard).

*Ubiquitous language.*

| Term | Meaning |
| ---- | ------- |
| Quiz specification | The ordered list of questions a quiz consists of, referenced by question id. Holds no state of a run. |
| Session | A quiz specification handed out to quizzers under a public id, with a unique name. |
| Attempt | One quizzer's run through a session, addressed by its own public id. Completed when every question of the specification has an answer. |
| Answer | One submission of selected option ids for one question of an attempt. Append-only; the most recent answer per attempt and question counts. |
| Session catalogue | The trainer's searchable list of all sessions (REQ_7). |
| Invitation | Label and question count of the session a trainer publishes to the quizzers (REQ_9). |
| Dashboard | The trainer's statistics of a session: attempt figures, and per-question and per-option figures (REQ_5). |

*Model.* Entities `QuizSession`, `QuizAttempt` and `Answer`. Tables: `quiz_session`, `quiz_session_question`, `quiz_attempt`, `answer`, `answer_selected_option`.

***Relationship between the contexts***

- *questions* is upstream and *session* is downstream. Dependencies point from session to questions only; questions never depends on session.
- Session references questions and options **by id only**, never through an association to a question entity. In the schema, the boundary consists exactly of the soft references without a foreign key: `quiz_session_question.question_id`, `answer.question_id` and `answer_selected_option.option_id`.
- Session conforms to the question types of questions: `QuestionType` appears in its wire formats (`QuestionDescriptorDto`, `DashboardQuestionDto`).
- Session needs question data in three places:
  - `AnswerService` needs the solution of the answered question, which it returns with every submitted answer.
  - `QuizAttemptService` needs the id and type of every question of the specification.
  - `SessionDashboardService` needs title, text, type, category labels and the options including their state.
- Session creates the questions of an imported session through `QuestionCommands`. No transaction spans both contexts (see the ADR on the session upload).
- `SeedDataInitializer` starts the import of the seed files and `WebConfig` configures the web layer as a whole, so both belong to neither context.

**Angular design principles**
This section is dedicated to applied design principles for the angular ui.

- questions are presented and submitted as angular forms (reactive forms)
- semantic correctness of selections in questions (e.g. selection of requested number of correct options) are validated by
form validation (e.g.: number of currently selected options exceeds the max number of correct options -> one selection is false for sure and would lead to 0 point when submitted)
- signals are the preferred way of handling state in components; component fields that represent state are declared as `signal`/`computed` rather than plain properties
- conversion from `Observable` to signal via `toSignal` is performed in the component (not in the service); services keep their `Observable<T>` return types, and the component is the layer that subscribes by binding the stream to a signal. This way we can keep the services reusable for consumers that may require observables.

**Java Spring Boot REST API design principles**
This section lists the design principles applied when creating Java Spring Boot REST APIs. They are derived from, and illustrated by, the existing quizzler API (`com.quizzler.api`).

- *Layered architecture with thin controllers*: each request flows through `controller -> service -> repository -> domain`. Controllers only translate between HTTP and method calls and immediately delegate to a service (see `QuestionController`, `QuizAttemptController`); all business rules, validation and persistence orchestration live in the service layer.
- *DTOs are the wire contract — entities never cross the controller boundary*: controllers accept and return only `*Dto` types, and the service is responsible for mapping domain entities to DTOs (e.g. a private `toDto`) and request DTOs to domain operations. This decouples the API from the persistence model so each can evolve independently. Returning a JPA entity from a controller is not allowed.
- *DTOs expose only what the client needs*: fields that must not leak are deliberately omitted from the DTO. `SinglePickQuestionDto` omits `correctOptionId` so the solution never reaches the client, and it carries a `type` discriminator field for forward-compatibility with future question types.
- *Immutable response DTOs, bindable request DTOs*: response DTOs are immutable (`final` fields, all-args constructor, getters only — see `QuizAttemptDto`, `QuizSessionDto`). Request-body DTOs (`AnswerSubmissionDto`, `QuizAttemptRequestDto`) provide a no-arg constructor plus fields/setters so Jackson can deserialize them.
- *No `@JsonCreator` on response DTOs*: an immutable response DTO carries its all-args constructor unannotated. Spring Boot registers `jackson-module-parameter-names` and `spring-boot-starter-parent` compiles with `-parameters`, so Jackson reads the real parameter names off a constructor with **two or more** arguments and binds it as a property-based creator without help. Annotating it adds noise that claims to be load-bearing and is not — `DashboardQuestionPageDto`, `SessionListItemDto` and `SessionPageDto` deserialize in the tests with nothing on them. The one case that genuinely needs `@JsonCreator(mode = JsonCreator.Mode.PROPERTIES)` is a **single**-argument constructor, where Jackson cannot tell "bind the one property" from "delegate the whole document"; `QuizSessionDto` is that case and keeps the annotation. The trade-off: constructor binding then rests on the build keeping `-parameters`. Losing it (dropping the Boot parent, hand-configuring the compiler plugin) breaks binding for *every* DTO at runtime rather than at compile time — which makes it a property of the build to protect, not something to pin per class.

- *Opaque public identifiers in the API, never internal database ids*: every externally referenced entity carries an internal `@GeneratedValue` `id` used solely for relational mapping, and a separate unique `publicId` (a random `UUID`). URLs, request bodies and response bodies reference `publicId` only; the sequential `id` never crosses the boundary, which prevents resource enumeration.
- *Resource-oriented, hierarchical URLs that express ownership*: nested resources are nested in the path, e.g. `/session/{sessionId}/attempt/{attemptId}/answer`. The base path is declared once per controller with a class-level `@RequestMapping`; individual operations add only their sub-path.
- *Use HTTP verbs and status codes for their defined meaning*: resource creation is `POST` and answers `201 Created` (`@ResponseStatus(HttpStatus.CREATED)`); reads are `GET` returning `200`. Error conditions are signalled with the matching status code, not a `200` carrying an error payload.
- *Services know nothing about HTTP — exceptions are mapped to status codes by a `@RestControllerAdvice`*: a service signals a failed precondition with a domain exception (`<Subject><Condition>Exception`, e.g. `SessionNotFoundException`) and never references `HttpStatus` or `ResponseStatusException`. A `@RestControllerAdvice` scoped to its controller via `assignableTypes` (e.g. `QuizAttemptExceptionHandler`, `QuizSessionExceptionHandler`) maps each exception to its status and returns the message as the body: `404` for a missing resource or one that does not belong to its parent in the path, `409` for a conflict with resource state, `500` for an inconsistency the client cannot resolve.
- *Cross-resource integrity and authorization are enforced in the service before any mutation*: a child operation verifies its parent relationship rather than trusting client-supplied ids — e.g. an attempt must belong to the session named in the URL, and an answer must belong to the attempt it targets, each verified in the service, which raises a domain exception on mismatch.
- *Constructor injection only*: collaborators are `private final` fields wired through a single constructor; field and setter injection are not used. This keeps dependencies explicit and lets services be unit-tested as plain objects (see the **Unit testing** conventions).
- *Transaction boundaries live on the service methods*: mutating use cases are annotated `@Transactional`, read-only queries `@Transactional(readOnly = true)`, and `spring.jpa.open-in-view=false` keeps the persistence context out of the web layer — DTOs are fully populated inside the transaction so no lazy-loading happens during serialization.
- *Cross-cutting web configuration is centralized*: concerns such as CORS are configured once in `WebConfig`, not scattered across controllers.
- *Endpoints are protected by default*: an endpoint requires trainer access unless its handler method is marked with `@PublicEndpoint`. Making one public also means adding it to the list in `TrainerAccessActiveTests`.



**Unit testing (Java)**
This section captures the conventions used for unit tests in the Java Spring Boot components. They apply to all back-end JUnit tests; the same spirit applies to Angular Jest tests where the tooling allows.

- *Object graph comparison for assertions*: a test asserts the **whole expected result object** against the actual result in a single comparison, rather than asserting field-by-field. On the back-end this is done with AssertJ's `assertThat(actual).usingRecursiveComparison().isEqualTo(expected)`. The expected object is built explicitly in the test body so the reader can see the full shape that is being verified. This keeps tests resilient to internal refactorings (no churn when fields are added) while still failing loudly when the contract changes.
- *Readable test method naming*: test methods follow the schema `methodUnderTest_when_condition_then_outcome` (or the shorter `methodUnderTest_condition_outcome`) with snake_case separators, e.g. `getSinglePickQuestion_which_exists_is_returned`, `getSinglePickQuestion_when_not_exists_throws`. The intent is that the method name reads as a sentence describing the scenario, so a test report acts as a behavioural specification of the system.
- *One scenario per test*: each test covers a single behavioural scenario (one happy path, one sad path, …). All assertions for that scenario live in the same test method — typically a single object-graph comparison plus, where applicable, an exception assertion. Granular per-field tests and defensive/meta tests (e.g. reflection-based DTO surface checks) are avoided.
- *Pure unit tests for service-layer code*: services are exercised without a Spring context — `@ExtendWith(MockitoExtension.class)` plus `@Mock` for collaborators and `@InjectMocks` for the unit under test. JPA-generated `id` fields are set with `ReflectionTestUtils.setField` rather than introducing test-only setters on production entities.

The `createSession_assigns_a_question_as_current_without_neighbours` test from `QuizSessionServiceTest` shows the pattern:

```java
@ExtendWith(MockitoExtension.class)
class QuizSessionServiceTest {

    @Mock
    private QuizSessionRepository quizSessionRepository;

    @Mock
    private QuestionRepository questionRepository;

    @InjectMocks
    private QuizSessionService quizSessionService;

    @Test
    void createSession_assigns_a_question_as_current_without_neighbours() {
        SinglePickQuestion question = new SinglePickQuestion("Title", "Text");
        ReflectionTestUtils.setField(question, "id", 42L);
        QuizSessionDto expected = new QuizSessionDto(SESSION_PUBLIC_ID, 42L, 0L, 0L);
        when(questionRepository.findAll()).thenReturn(List.of(question));
        when(quizSessionRepository.save(any(QuizSession.class))).thenAnswer(call -> call.getArgument(0));

        QuizSessionDto dto = quizSessionService.createSession();

        assertThat(dto.getPublicId()).isNotBlank();
        assertThat(dto).usingRecursiveComparison().ignoringFields("publicId").isEqualTo(expected);
    }
}
```

- *Component tests for the back-end through its HTTP surface*: a controller and the slice of the system behind it (service, repository, persistence) are tested together as one component, exercised only through the REST API — never by calling Java methods directly. The full application is started with `@SpringBootTest(webEnvironment = RANDOM_PORT)` and `@AutoConfigureWebTestClient`; an in-memory H2 database (`src/test/resources/application.properties`) replaces PostgreSQL so the test owns its data. Requests are issued with an injected `WebTestClient`, fixtures are seeded and cleared per test via the real repositories in a `@BeforeEach`, and the response body is asserted as a DTO with the object-graph comparison above. `QuizSessionControllerTest` is the reference example: it drives `POST /session` and `GET /session/{publicId}` end to end, seeds exactly one question so the randomly assigned `currentQuestion` is deterministic, and excludes the server-generated `publicId` from the recursive comparison (`ignoringFields("publicId")`) while still asserting it is non-blank.

The `createSession_assigns_the_only_question_as_current` test from `QuizSessionControllerTest` shows the pattern:

```java
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
public class QuizSessionControllerTest {

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private QuizSessionRepository quizSessionRepository;

    private Long seededQuestionId;

    @BeforeEach
    void seedTestData() {
        quizSessionRepository.deleteAll();
        questionRepository.deleteAll();

        SinglePickQuestion question = new SinglePickQuestion(QUESTION_TITLE, QUESTION_TEXT);
        seededQuestionId = questionRepository.save(question).getId();
    }

    @Test
    public void createSession_assigns_the_only_question_as_current(@Autowired WebTestClient webTestClient) {
        QuizSessionDto expected = new QuizSessionDto(null, seededQuestionId, 0L, 0L);

        webTestClient.post().uri(SESSION).exchange()
                .expectStatus().isCreated()
                .expectBody(QuizSessionDto.class)
                .value(dto -> {
                    assertThat(dto.getPublicId()).isNotBlank();
                    assertThat(dto).usingRecursiveComparison()
                            .ignoringFields("publicId")
                            .isEqualTo(expected);
                });
    }
}
```

Design Decisions 
================

- **Use gRPC** for realizing RPCs from the client to the backend. As upcoming versions may need bidirectional streaming capabilities (e.g.: collecting currently selected answers from all quizzers (answer collection)) and the interface should be ideomatic, gRPC was favoured over REST. 

-- **Use capabilities of angular forms for semantic validation** for semantic validation of questions (e.g.: if all requested options are selected) angular forms will be used. The special logic behind single pick, pick or decision questions regarding the number of options that can be selected is covered by form validation. Alternatively this validation logic could be seen as part of the model classes but this would lead unnecessary complexity and circumvent angular and html form caopabilities. 

- **The attempt DTO carries the whole question sequence of the session, so the client advances on its own.** `QuizAttemptDto` exposes `questionIds` — the ordered ids of the session's `QuizSpecification` — and a `completed` flag. It deliberately carries **no current-question field**: the client loads the attempt once when the quiz step opens, starts at the first entry of the sequence and walks it in memory, instead of asking the API for the next question after every submission (one round trip per question on the critical path of a live, time-boxed session). The sequence is presented in **specification order** (`@OrderColumn position`), which is the order the participant works through it. Exposing the ids leaks nothing: evaluation stays server-side and `SinglePickQuestionDto` still omits `correctOptionId`.

    A consequence accepted deliberately: because the position lives only in the browser, reloading mid-quiz restarts the attempt at the question in the URL rather than at the first unanswered one. Resuming an interrupted attempt is not a requirement of the current iteration; the already-submitted answers are unaffected, since they are persisted per question.

- **The progress of an attempt is derived from its answers, never stored as a pointer.** `QuizAttempt` deliberately holds no "current question" column: whether the attempt is finished is computed by checking that every question of the specification has an `Answer` row for the attempt. A stored pointer would be a second source of truth for a fact the answers already record, and the two can drift apart (an answer written while the pointer update is lost leaves the attempt stuck). This derivation is the single source of truth behind the `completed` flag of `QuizAttemptDto`.

- **ADR: the two category labels of a decision question live in two nullable columns of `question`, not in a side table.** *(accepted, 2026-08-10 — REQ_4)*

    *Context.* A decision question (REQ_4) maps every option to one of two question-specific categories, e.g. *is affected* / *is not affected*. The only data it adds over the existing types are those two labels: which category an option belongs to is already expressed by `question_option.state` (`CORRECT` = positive category, everything else = negative category). The hierarchy is mapped `SINGLE_TABLE` with a `type` discriminator.

    *Decision.* `DecisionQuestion` adds `positive_category` and `negative_category` to the shared `question` table. Both are nullable and null for every other question type. The positive category is the one whose options carry `OptionState.CORRECT`, and it is the one presented first.

    *Alternatives.* A 1:1 side table `decision_question_category` keyed by `question_id`, mapped as a `@SecondaryTable` on the subclass, was considered and rejected. It reads cleaner — no nullable columns on the shared table — but it buys less than it looks like here: `QuestionRepository` is a `JpaRepository<Question, Long>`, so every question read is polymorphic and would pay an outer join to a table that is empty for all other types. Its integrity argument does not hold either, because `spring.jpa.hibernate.ddl-auto=update` adds columns and tables to an existing schema but does not retrofit constraints — so *"a decision question names both categories"* is enforced in the application in both designs (`SeedDataInitializer.validate`) rather than by the database.

    *Consequences.* Adding the type costs no join and no new table; existing databases pick up two nullable columns automatically on the next start. In exchange, `question` starts collecting subtype-specific columns — acceptable for one type, but the point to revisit when a second type brings its own data, since the nullable columns then stop being self-explanatory. Two further consequences are accepted deliberately: the database does not prevent a non-decision question from carrying category labels, and the presentation order of the categories is tied to the option states, so an author who wants the other label first has to invert both the labels and the `CORRECT` marks. Should categories ever grow beyond two (rejected for now), this design is not the migration path anyway — N categories force the option's category to become a reference instead of the `state` flag, which is the larger part of that change.

- **ADR: post-session option statistics reach the question components through one optional input on the shared contract, not through a parallel set of review components.** *(accepted, 2026-08-16 — REQ_6)*

    *Context.* Every question type is rendered by its own component — `SinglepickComponent`, `MultipickComponent`, `DecisionComponent` — and all three extend `QuestionComponentBase`, which implements the shared `QuestionComponent` contract in `question/questioncomponent.ts`. `QuizAttemptStepComponent` picks the matching one in a `@switch` over the question type and binds the contract's members explicitly per branch. REQ_6 asks for the *same* question display after a session, enriched per option with how the quizzers answered, and explicitly requires the existing components to be reused rather than a second rendering of the option list.

    *Decision.* The contract gains one optional member, `optionStats`, carrying the per-option figures keyed by option id. It is declared once on `QuestionComponentBase` and defaults to `undefined`, which is the convention the contract already uses for "not applicable yet" (`correctAnswer` is absent exactly as long as the question is unanswered, and `isEvaluated` is derived from it). Each concrete template gains a branch that renders the figures for an option when they are present. During an attempt the container binds nothing, the input stays `undefined` and no statistics markup is produced; in the dashboard's question detail the container computes the figures from the session's answers and binds them to the same component.

    *Alternatives.* Two were considered and rejected. **A separate review component per question type** duplicates the option layout, the labels and the correct/wrong styling that the quiz-taking components already own, and forces two templates per type to be kept in sync as the UI evolves — the cost grows with every question type, and REQ_6 asks for reuse precisely to avoid it. **Attaching badges from outside via `@angular/cdk/overlay`**, locating the options by DOM query, was rejected because it trades the type system for CSS-selector matching that breaks silently on any markup change, and adds overlay positioning, responsiveness and `OverlayRef` disposal as bookkeeping. That technique earns its complexity when the enriched UI is opaque third-party code; we author these components ourselves.

    *Consequences.* The change is additive: the quiz-taking flow is untouched because the input defaults to absent, and the statistics are testable like any other input via `fixture.componentRef.setInput`. Because the member is declared on `QuestionComponentBase`, a new question type inherits it for free — only the template branch is per-type work, not the input declaration. Two costs are accepted. The contract now carries a member that is meaningful in only one of its two usage contexts, which widens `QuestionComponent` from "a question being answered" towards "a question being displayed"; if a third context appears, splitting the contract is the point to revisit. And because the attempt step binds contract members explicitly in each `@switch` branch rather than passing an input map, every container that renders questions has to bind `optionStats` in every branch — the dashboard container pays this once per question type, and a future move to `NgComponentOutlet` would remove it.

    *Open point.* The shape of the per-option figure is **not** settled by this ADR and must be reconciled with REQ_5 before implementation. The draft that motivated this decision assumed `{ correctCount, wrongCount, totalCount }` per option, whereas [REQ_5](../requirements/REQ_5_Session_Dashboard.md) specifies a pick count plus a correctness marker that is a property of the question definition rather than a count. The transport decided here is independent of that choice.

- **ADR: the session dashboard is served as a summary resource plus a paged question resource, and its per-option figure on the wire is a pick count with a definition-level correctness marker.** *(accepted, 2026-08-22 — REQ_5)*

    *Context.* [REQ_5](../requirements/REQ_5_Session_Dashboard.md) asks for statistics of a conducted session: two attempt figures, then every question of the session's specification with its correct/incorrect figures and the per-option pick figures — the question list loading incrementally while the trainer scrolls, in an order that stays stable across loads. The figures are not readable from a single table: an answer is correct only when its selection *equals* the question's set of correct options, at most one answer per attempt and question counts (the most recent one), and the denominator is the number of answers submitted for that question rather than the number of attempts. The dashboard also has to render for a session nobody has played yet, and it is the first read in this system that discloses the solution.

    *Decision.* Two endpoints on `SessionDashboardController`, both `GET` and both read-only: `/session/{publicId}/dashboard` returns `startedAttempts`, `finishedAttempts` and `questionCount`; `/session/{publicId}/dashboard/questions?page=&size=` returns one slice of the list with the per-question figures and the per-option figures inline. The slice is cut from the specification's question id list — `page * size` into that list — so the order is the specification's and cannot drift between two loads; `size` defaults to 20 and is capped at 100. The aggregation runs in `SessionDashboardService` in Java over two queries per call, not in JPQL. On the wire the per-option figure is `{ optionId, text, correct, pickedCount }` and the question carries `answerCount`: **counts only**, with the share derived by the client, and `correct` stating whether picking the option is part of the solution rather than what any single answer did. This is also the shape the open point of the REQ_6 ADR above asks to reconcile with REQ_5. The three list states are derived from the same figures — `answerCount == 0` is unanswered, `incorrectCount > 0` is marked — instead of being transported as a fourth field.

    *Alternatives.* **One unpaged dashboard payload** was rejected: it contradicts the incremental loading REQ_5 asks for and grows with the 40+ question iSAQB specification, every question carrying its full option list. **JPQL aggregate queries** were rejected because the two rules that matter — set equality against the correct options and "latest answer per attempt" — turn into awkward query strings and would scatter the counting rules that REQ_6's question detail has to reuse; the data volume of one training session does not justify that trade. **A rounded percentage or a fraction on the wire** was rejected because the client can divide: sending a share as well makes the payload carry a derived value that can disagree with its own inputs after rounding. **Loading the option figures only when the accordion opens** was rejected for the list view — it turns one scroll into n requests — although the per-question resource it implies is close to what REQ_6 will need.

    *Consequences.* The trainer-facing surface is one controller class, so REQ_8 protects it by class or path in one place, and nothing quizzer-facing has to change. `SessionDashboardService` is the single home of the counting rules and is unit-testable without a database. Three costs are accepted. The client pays two requests to render the first screen. The summary counts finished attempts by grouping `(attempt, question)` pairs of the whole session in memory, which is bounded by attempts × questions and is the figure to revisit first if a session ever grows past a training group. And a question id in the specification that resolves to no question is skipped in the content while `totalElements` still counts it, so a page can be shorter than its size — the same tolerance `QuizAttemptService` already applies to a specification whose ids are soft references.

- **ADR: the session list of REQ_7 is served by its own trainer-facing controller and service over the existing session entity and repository, not by extending `QuizSessionController`.** *(accepted, 2026-08-24 — REQ_7; superseded 2026-10-23 by the ADR on the session resource below)*

    *Context.* [REQ_7](../requirements/REQ_7_Find_And_Navigate_To_Statistics_Session.md) adds a page that lists all sessions with label, public id and question count, searchable and loaded incrementally, from which the trainer reaches the dashboard of [REQ_5](../requirements/REQ_5_Session_Dashboard.md) and, once it exists, the publish view of REQ_9. The session already has a controller and a service: `QuizSessionController` exposes `POST /session` and `GET /session/{publicId}`, and the latter is part of the quiz-taking flow that [REQ_8](../requirements/REQ_8_Trainer_Access_Control.md) explicitly requires to stay reachable without any authentication. The session list is its opposite — it discloses every quiz link of the installation at once and is trainer-only. Both are about the same noun, which is what makes the question "extend or add?" worth deciding rather than defaulting.

    *Decision.* Split by audience, not by noun. The **domain and the repository are extended**: `QuizSession` gains the optional `name` REQ_7 introduces, and `QuizSessionRepository` gains the paged, filtered finder — one aggregate keeps one repository, so every query over `quiz_session` stays in one interface next to `findByPublicId`. Everything above them is **new and trainer-scoped**: `SessionCatalogController` with a `SessionCatalogService` behind it, and its own wire format — a list item carrying `{ name, publicId, questionCount }` and a slice DTO mirroring `DashboardQuestionPageDto`'s `page` / `size` / `totalElements` / `last`. `QuizSessionController`, `QuizSessionService` and `QuizSessionDto` are not touched; `QuizSessionDto` stays the quizzer's `publicId`-only payload. Filtering and paging happen in one query, and the question count is part of that same projection. The UI mirrors the split with a `session-catalogservice.ts` beside `session-dashboardservice.ts`, leaving `quiz-sessionservice.ts` to the quiz flow.

    *Alternatives.* **Adding `GET /session` to `QuizSessionController`** was rejected because it makes one class serve both audiences. The comment on `SessionDashboardController` — *"the whole class is the surface REQ_8 has to put behind trainer authentication"* — is only true while a controller has exactly one audience; a mixed class forces REQ_8 to protect per method instead of per class or path, and REQ_8 would have to split the class later anyway. **A second repository over `QuizSession`** was rejected: two interfaces over one table, with `findByPublicId` reachable through both. **Extending `QuizSessionDto` with the name and the question count** was rejected because it grows an anonymous payload to serve a trainer view and couples the quizzer's response to a page it does not take part in. **Extracting a generic `PageDto<T>`** was deferred rather than rejected: with the dashboard slice this makes two, one short of the point where the extraction pays for itself, and it is mechanical whenever the third arrives.

    *Consequences.* The trainer surface keeps its shape of one controller class per view — `SessionDashboardController`, now `SessionCatalogController` — so the open point REQ_7 hands to REQ_8, protecting by path prefix versus enumerating endpoints, stays a one-line `@RequestMapping` change per class instead of a class split. Three costs are accepted. A second controller/service pair appears for what is initially a single endpoint. The slice DTO is duplicated on the API and again on the client, until the third page justifies a generic one. And the question count has to be produced by the projection itself: `QuizSpecification.questionIds` is a lazy `@ElementCollection`, so reading it per row costs one select per listed session and risks a lazy-initialisation failure outside the transaction — the same N+1 shape the REQ_5 ADR avoided by aggregating in the service.

    *Open point.* The path the trainer endpoints live under is **not** decided here. `SessionCatalogController` can carry `GET /session` next to the public `GET /session/{publicId}` without a mapping conflict, but whether the trainer endpoints move below a common prefix is [REQ_8](../requirements/REQ_8_Trainer_Access_Control.md)'s decision, and this ADR only ensures that carrying it out costs one annotation per class.

    *Update 2026-12-30:* decided by the REQ_8 ADR on the interceptor. The paths stay as they are; public endpoints are marked individually.

- **ADR: `quizzler-api` is divided into the two bounded contexts *questions* and *session*.** *(accepted, 2026-09-10 — maintenance)*

    *Context.* The API is a single layered application (`controller → service → repository → domain`): all entities share one `domain/` package, and every service can use every repository. Two groups of concepts have grown in it that change for different reasons. One is the question types and their solution (REQ_3, REQ_4). The other is sessions, attempts, answers and the trainer's views of them (REQ_5, REQ_7, REQ_9). The package structure does not show this split. `AnswerService`, `QuizAttemptService` and `SessionDashboardService` read `Question` entities directly through `QuestionRepository`, and nothing keeps session code from depending on how a question is modelled internally — for example, that the category of a decision option is expressed by its `OptionState`. The schema, however, already separates the two groups: the only references between them are soft references without a foreign key.

    *Decision.* The API is organised into two bounded contexts, each with its own model and ubiquitous language, as described in *Cross-cutting Concepts → Bounded Contexts*:

    - **questions** owns `Question` with its subtypes and options, the option state, the question types and `GET /question/{questionId}`.
    - **session** owns quiz specification, session, attempt and answer, together with the quizzer endpoints below `/session` and the trainer-facing session catalogue, invitation and dashboard.

    *questions* is upstream and does not depend on *session*. *session* references questions and options by id only and never holds an association to a question entity. Attempts and answers belong to *session* rather than to a context of their own.

    *Alternatives.* **Keeping one model without contexts** was rejected: it leaves the dependency of session code on question internals unrestricted, and every new question type or trainer view widens that dependency. **A third context for attempts and answers** was rejected: an attempt exists only within a session. Its URL is nested below the session (`/session/{sessionId}/attempt/…`), its completion is defined against the session's specification, and the dashboard's counting rules aggregate attempts and answers per session, so every dashboard query would cross a context boundary. **A separate context for the trainer views** (session catalogue, dashboard) was rejected: they are read models over the same session, attempt and answer data. Their split by audience is already achieved with separate controller classes (see the REQ_7 ADR) and does not need a separate model.

    *Consequences.* The boundary follows the existing soft references, so the decision does not require changes to tables, REST paths or wire formats. The following costs are accepted:

    - Session has to obtain question data across the boundary in three places: answer submission, the question sequence of an attempt, and the dashboard. The dashboard needs the solution, so the boundary has to carry it to session code, even though the quizzer-facing question wire format still never discloses it.
    - Session keeps conforming to `QuestionType` in its wire formats. Making attempts independent of the question type (see `refactoring_notes.md`) would remove this dependency, but requires UI changes as well.
    - Integrity across the boundary is still not enforced by the database: deleting a question or an option leaves dangling ids in specifications and answers, as it does today.
    - `SeedDataInitializer` creates data of both contexts and therefore stays outside of them.
    - Until the refactoring is carried out, the Building Block View (level 2) still shows the layered package structure.

    *Open point.* Two things are **not** decided here. The first is how session obtains question data: through a published interface of *questions* that returns read models, or by using its repository directly. Whether the boundary is enforced by an architecture test is decided together with this. The second is the package layout inside each context: layers per context, or domain / application / infrastructure.

- **ADR: Session and attempt ids are generated with `UUID.randomUUID()`.** *(accepted, 2026-10-05 — maintenance)*

    *Context.* `QuizSessionService` and `QuizAttemptService` give each new session and attempt a string id from `UUID.randomUUID()` (version 4, 122 random bits). Random UUIDs can collide in theory, and the generator does not check whether an id already exists.

    *Decision.* `UUID.randomUUID()` is used without a uniqueness check or retry. Quizzler creates few sessions and attempts, so the chance of a collision is negligible (about 50% only after roughly 2.7 × 10¹⁸ ids). The risk is known and accepted.

    *Consequences.*
    - No extra round-trip to the database and no retry logic when an entity is created.
    - The primary key constraint is the only safety net. In the unlikely event of a collision, the insert fails and the request returns an error. No data is overwritten.
    - Revisit this decision if ids are ever generated outside the JVM or at a much higher volume.

- **ADR: a session is served as one resource with one representation by `QuizSessionController`; the session catalogue is a UI concept, not an API resource.** *(accepted, 2026-10-23 — maintenance; supersedes the REQ_7 ADR above)*

    *Context.* The REQ_7 ADR split the session endpoints by audience: `SessionCatalogController` served the trainer's list (`GET /session`) and, for REQ_9, a single session as `GET /session/{publicId}/invitation`, while `QuizSessionController` kept `POST /session` and the quizzer's `GET /session/{publicId}` with the `publicId`-only `QuizSessionDto`. Both controllers were mapped to `/session`. In practice the split caused friction instead of isolation: the same session had two representations under two paths, `SessionNotFoundException` was mapped by two exception handlers that each had to be scoped to one controller, and a test had to guard that `/session/{publicId}/invitation` and `/session/{publicId}` did not collide. Modelling the catalogue as an entity of its own was considered and rejected, because it owns no data: every field of a catalogue entry is read from `quiz_session` and `quiz_specification`. The catalogue exists only as a page of the UI; the API needs sessions, and `GET /session` already is their collection.

    *Decision.* One resource, one controller, one representation of a single session.
    - `QuizSessionController` serves `POST /session`, `GET /session` (the paged, searchable list) and `GET /session/{publicId}`. `SessionCatalogController` and `SessionCatalogExceptionHandler` are removed; `QuizSessionExceptionHandler` maps the errors of the whole resource.
    - `GET /session/{publicId}` returns the list-item shape `SessionListItemDto` (`publicId`, `name`, `questionCount`), so an entry of the list and a single session look the same. `/session/{publicId}/invitation` is removed; the publish view of REQ_9 reads `GET /session/{publicId}`. `POST /session` still returns `QuizSessionDto`.
    - The services stay split by responsibility, not by audience: `QuizSessionService` creates sessions, `SessionCatalogService` reads them (the list and the single session). Both stay in the *session* context.
    - No entity, table or schema change is involved.

    *Alternatives.* **Extending `QuizSessionDto` with `name` and `questionCount`** and dropping `SessionListItemDto` would leave a single DTO for every session payload, including the response of `POST /session`. It was rejected for now because it rewrites the list contract and most of its tests for no behavioural gain. **A dedicated catalogue resource** (e.g. `/catalogue/sessions`) or a catalogue package was rejected: it would separate a read view from the session it belongs to, and the packages of `quizzler-api` stand for bounded contexts.

    *Consequences.*
    - The quizzer's `GET /session/{publicId}` now also carries the session's `name` and `questionCount`. REQ_8 protects the solutions and the list of all sessions; the name of the one session a quizzer already holds the link to is neither. The quiz flow reads only `publicId` and is unaffected.
    - REQ_8 stays enforceable by path and method: the trainer-only list is exactly `GET /session`, while `GET /session/{publicId}` and `POST /session/{publicId}/attempt…` stay public. The REQ_7 ADR's option of protecting trainer endpoints by moving a whole controller below a prefix no longer applies to the list; moving it below a prefix later means taking it out of `QuizSessionController` again.
    - The *Alternatives* of the bounded-context ADR above refer to the REQ_7 ADR for the split by audience into separate controller classes. For the session list this no longer holds; the dashboard keeps its own `SessionDashboardController`.
    - `SessionCatalogControllerTests` keeps its name for the end-to-end tests of the list and of the single session, although the controller it is named after no longer exists.
    - *Update 2026-10-28:* `POST /session`, `QuizSessionService` and `QuizSessionDto` were removed on purpose. Questions and sessions are created only from the seed data, so `QuizSessionController` serves only `GET /session` and `GET /session/{publicId}`.
    - *Update 2026-12-23:* REQ_11 reintroduces creating sessions through the API, as an idempotent import of a session file. See the ADR on the session upload below.

- **ADR: the database schema is managed by Flyway migrations; Hibernate only validates it.** *(accepted, 2026-10-28 — maintenance)*

    *Context.* Until now Hibernate derived the schema from the JPA entities and applied it with `spring.jpa.hibernate.ddl-auto=update`. That mode only adds tables and columns. It never drops a table or column, never changes a type or constraint, and cannot backfill data. Each removal left a trap in existing databases: `quiz_attempt.question_id NOT NULL` survived the removal of `QuizAttempt.questionId` and broke every new attempt, and the folded-in `quiz_specification` table is still present in every database created before that change. Neither problem could be caught by the tests, because they built a fresh H2 schema with `create-drop`. Demo instances on Render are set up from scratch and must get exactly the schema the code expects, with no manual SQL (see quality goal *Operability*).

    *Decision.* Flyway (`flyway-core`, version managed by Spring Boot 2.7) owns the schema.
    - Migrations are plain SQL scripts in `api/quizzler/src/main/resources/db/migration`, named `V<n>__<subject>.sql`. `V1__baseline.sql` reproduces the schema Hibernate generated from the entities at the time Flyway was introduced. The two cross-context id references (`quiz_session_question.question_id`, `answer.question_id`) deliberately stay without a foreign key, in line with the bounded-context ADR.
    - Spring Boot runs Flyway on every start of the API, before the JPA layer and before `SeedDataInitializer`. No separate Flyway command or deploy step is needed.
    - `spring.jpa.hibernate.ddl-auto=validate`: Hibernate no longer changes the schema. It checks at startup that the entities match it, and the API refuses to start if they don't.
    - The tests run the same migrations on H2 in `MODE=PostgreSQL` with `validate`, so every test run checks that the migrations and the entities fit together.

    *Alternatives.* **Keeping `ddl-auto=update`** was rejected for the reasons in the context. **Liquibase** would do the job as well. It was rejected because its changelog format (XML/YAML) is a second language next to SQL, and its database independence buys nothing for a project that runs on PostgreSQL only. **Generating migrations from the entities** (e.g. Hibernate's schema export) was rejected as the ongoing workflow: the generated DDL carries hash-named constraints and cannot express data migrations. It was used once to derive the baseline.

    *Consequences.*
    - Every schema change is a new script plus the matching entity change. An applied script must never be edited: Flyway stores a checksum for each and refuses to start if one changes.
    - Databases created by `ddl-auto=update` have no Flyway history, and Flyway refuses to migrate a non-empty schema without one. They have to be dropped and recreated once: the local database, the docker-compose volume `quizzler-db-data` and the KIND PVC. This also removes the leftovers described above. A database whose data must be kept would need `spring.flyway.baseline-on-migrate` instead, which is not used, because no such database exists yet.
    - Dropping a database and starting over remains possible at any time. Flyway rebuilds the schema from the scripts and the seed data is inserted again.
    - As long as no instance holds data worth keeping, applied scripts may still be changed, provided that every database is recreated afterwards. Once that changes, new scripts are the only way to change the schema.
    - Flyway 8.5 is not tested against the H2 version used by the tests and logs a warning about it. This is accepted, because H2 runs the tests only.

- **ADR: a session upload is an idempotent import coordinated by *session*, without a transaction across the contexts.** *(accepted, 2026-12-23 — REQ_11)*

    *Context.* An uploaded file contains sessions together with their questions, so one import writes to both bounded contexts. It shall remain possible to place *questions* and *session* in different databases. An import can be interrupted at any point.

    *Decision.*
    - *session* owns the use case. It creates questions through a port of its own, implemented in `session.acl` on top of a new command interface in `questions.api`. *questions* still does not depend on *session*.
    - No transaction spans both contexts. Each context commits its own writes locally.
    - The whole file is validated before the first write.
    - For each session, the questions are written first and the session last. The session, its name and its complete question list are written in one local transaction of *session*.
    - Both steps are idempotent:
      - *questions* identifies a question by a unique key over its content (type, title, text, categories, ordered options and their state). It returns the id of an existing question with that key, or creates the question. Stored questions are not modified by an import.
      - *session* identifies a session by its `sessionId`. It creates the session, or replaces its name and question list with those in the file.
    - The file also wins when its content has changed and the session already has attempts.
    - A failed import is repaired by uploading the same file again. There is no compensation or automatic resume.

    *Alternatives.*
    - **One transaction across both contexts** was rejected: it ties them to one database.
    - **A saga with compensation** was rejected: compensation can itself be interrupted, while repeating the import needs no additional state.
    - **Identifying questions by session and position** was rejected: inserting or reordering questions would attach recorded answers to different questions.
    - **A separate upload context** was rejected: it would have no model of its own.
    - **Rejecting changed content once a session has attempts** was rejected: a mistake in a question could then no longer be corrected by uploading the file again.

    *Consequences.*
    - After an interruption, the database may not match the file: some sessions may be imported and others not, and questions may exist that no session references. A session never becomes visible with an incomplete question list.
    - Replaced questions stay stored without a reference. Cleaning them up is not part of this decision.
    - Answers to changed or removed questions stay stored but disappear from the dashboard, and finished attempts can count as unfinished again. Accidentally reusing a `sessionId` overwrites that session's name and question list.
    - Sessions with an identical question share it. Editing questions in place would need a new decision.
    - Both keys need a unique constraint, so that concurrent uploads create no duplicates.
    - Questions stored before this change need their content key backfilled. Otherwise, re-uploading a seeded session replaces its questions and its dashboard no longer shows the earlier answers.

- **ADR: trainer access is enforced by the API, not by nginx.** *(accepted, 2026-12-30 — REQ_8)*

    *Context.* REQ_8 separates trainers from quizzers by a cookie holding a shared secret. The check could be done by the nginx in front of the API (REQ_13) or by the API itself. The API shall also be deployable without nginx, and on Render and in Docker Compose it is reachable under its own address.

    *Decision.* The API checks the cookie on every request to a protected endpoint. The secret is an environment variable of the API; without it the access control is inactive. nginx only forwards requests and knows neither the secret nor which endpoints are protected.

    *Alternatives.*
    - **Checking in nginx** was rejected: every request that reaches the API directly would bypass it, and the list of public endpoints would be maintained apart from the code that defines them.
    - **Checking in both** was rejected: it duplicates the rule and the secret without protecting anything more.

    *Consequences.*
    - The protection is the same in every deployment and is covered by the tests of the API.
    - Unauthorized requests reach the API. This is acceptable at the expected load.
    - If the UI and the API have different origins, CORS has to allow credentials for the configured origins. If they are also different *sites*, as with two subdomains of `onrender.com`, browsers may block the cookie. Such a deployment needs REQ_13 or a common domain.

- **ADR: the access control is a Spring MVC interceptor, without Spring Security.** *(accepted, 2026-12-30 — REQ_8)*

    *Context.* REQ_8 needs one check: does a cookie equal a configured secret? There are no users, roles, login or server-side sessions. An endpoint added later must be protected unless it is explicitly made public.

    *Decision.* A `HandlerInterceptor` in `config/` answers a request without a valid cookie with an empty 401 before the controller is called. Handler methods marked with `@PublicEndpoint` are exempt; everything else is protected. The secret is compared in constant time.

    *Alternatives.*
    - **Spring Security** was rejected for now: it adds a dependency and defaults, such as login, CSRF tokens and session handling, that would mostly have to be switched off or adapted.
    - **A servlet filter with a list of public paths** was rejected: the list is separate from the endpoints, and the filter runs before the CORS handling of Spring MVC. The browser would then hide a 401 from a UI on another origin.

    *Consequences.*
    - Whether an endpoint is public is visible at its handler method.
    - We are responsible for the security-relevant code. Tests have to cover every public and every protected endpoint.
    - The interceptor must let internal error dispatches pass. Otherwise a 404 of a public endpoint would become a 401.
    - There is no CSRF token. Protection against forged requests relies on the `SameSite` attribute of the cookie, on CORS and on the import accepting JSON only.
    - Revisit this decision if trainers get individual accounts, roles or a login.

- **ADR: the routing guard asks a dedicated endpoint whether the caller has trainer access.** *(accepted, 2026-12-30 — REQ_8)*

    *Context.* The UI has to know before opening a trainer view whether the caller has access. It cannot read the cookie, which can be `HttpOnly`, and does not know whether the access control is active.

    *Decision.* The API offers `GET /trainer-access`. It is an ordinary protected endpoint without content: 204 with access or with inactive access control, 401 otherwise. The guard calls it before opening a trainer view. A 401 leads to the page about missing access, any other failure to the error page.

    *Alternatives.*
    - **Calling an existing protected endpoint**, such as `GET /session`, was rejected: it loads data only to discard it and ties the guard to an unrelated contract.
    - **No guard, reacting only to the 401 of the view's own requests** was rejected: the view would open first, and the publish view would never be blocked, because it only reads the public `GET /session/{publicId}`.
    - **Reading the cookie or a flag in the UI** was rejected: it rules out `HttpOnly` and needs configuration in the UI.

    *Consequences.*
    - Opening a trainer view costs one additional small request.
    - The endpoint has no logic of its own, so its answer cannot diverge from the actual protection.
    - Access can end after the guard has run. The UI therefore also handles a 401 of any later request.
    - The guard is usability, not security. The publish view can be opened by bypassing it, but it shows only data that is public anyway.

Quality Requirements 
====================

Quality Tree 
------------

Is kept empty.

Quality Scenarios 
-----------------

Is kept empty.

Risks and Technical Debts 
=========================

**Technical Debts**

- QuizAttemptController -> rename publicId to sessionId for better readability
- Transactional annotation on QuizAttemptService are only necessary for test run against h2

Glossary 
========

| Term                              | Definition                        |
| --------------------------------- | --------------------------------- |
| Participant                           | A person that participates to a quizz in answering questions              |
| Quizz                             | A sequence of questions           |
| Quizzrun                          | A run through the questions of a quizz                  |



