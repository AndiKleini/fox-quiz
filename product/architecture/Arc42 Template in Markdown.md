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

The top three quality goals for the architecture, in priority order:

| Priority | Quality Goal | Motivation / Scenario |
| -------- | ------------ | --------------------- |
| 1 | **Availability** | A quiz session is live and time-boxed: participants and the moderator must be able to join, answer, and see results without interruption. The system stays responsive while a session runs, and a single failing pod must not take down the ongoing quiz (hence two replicas per application workload). |
| 2 | **Security** | Correct answers must never leak to participants before evaluation — DTOs deliberately omit `correctOptionId` so the solution never reaches the client. |
| 3 | **Usability** | Both the moderator and the participants use the app under time pressure during a live session. Joining a quiz and submitting an answer must be simple, self-explanatory, and give immediate visual feedback (e.g. the correct answer is highlighted immediately after submission). |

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

It is planned to deliver the product in iterations:

- ***Version 1:*** 
Users can enter a single quizzround and go through the questions on their own. After each submission of an answer the result is dieplayed to the quizzer immediately. The trainer can view statistics to the current quizzrun on demand.

- ***Version 2:***
Has to be defined.

**Technology stack**
- Java Springboot for API
- Angular for FE (Web)
- PostgreSQL

Building Block View
===================

The system is one self-contained web application (*quizzler*) with an Angular
frontend and a Spring Boot backend API, collaborating over synchronous REST
calls.

Level 1 — Whitebox Overall System
---------------------------------

Application building blocks only (infrastructure such as the database is
intentionally omitted here — see the Deployment View for those).

```mermaid
flowchart TB
  subgraph fe["Frontend (Angular)"]
    qui["quizzler-ui"]
  end

  subgraph be["Backend API"]
    qapi["quizzler-api<br/>Spring Boot / Java"]
  end

  qui -->|REST| qapi

  classDef ui fill:#e0f2fe,stroke:#0284c7,color:#0c4a6e;
  classDef api fill:#ede9fe,stroke:#7c3aed,color:#4c1d95;
  class qui ui;
  class qapi api;
```

| Building block | Responsibility |
| -------------- | -------------- |
| **quizzler-ui** | Angular SPA for participants/moderator: join a quiz, answer single-pick questions, see results. Talks to `quizzler-api` over REST. |
| **quizzler-api** | Core domain backend: questions, quiz sessions, attempts and answers. |

Level 2 — Internal Structure of the Building Blocks
---------------------------------------------------

### quizzler-ui (Angular)

Standalone-component application (no NgModules). All wiring is done in
`app.config.ts`; navigation between the steps of a quiz session is expressed
as routes, so the URL is the single source of truth for "where am I in the
quiz" (`sessionId` / `attemptId` / `questionId`).

Three layers:

- **Routed components** — one component per step of the quiz session.
- **Presentational component** — `SinglepickComponent`, the only question-type
  component so far; owned by the attempt step, never routed to directly.
- **Services** — root-provided, stateless HTTP facades over `quizzler-api`;
  they map the JSON payloads onto the plain data classes in `entities/`.

```mermaid
flowchart TB
  subgraph boot["Bootstrap"]
    main["main.ts"]
    cfg["app.config.ts<br/>provideRouter · provideHttpClient"]
    rts["app.routes.ts"]
  end

  app["AppComponent<br/><i>quizzler-app-root</i><br/>&lt;router-outlet&gt;"]

  subgraph routed["Routed components"]
    direction TB
    sess["QuizSessionComponent<br/><i>/quiz-session/:sessionId</i>"]
    step["QuizAttemptStepComponent<br/><i>…/attempt/:attemptId/question/:questionId</i>"]
    fin["QuizAttemptStepFinalComponent<br/><i>…/attempt/:attemptId</i>"]
    err["ErrorComponent<br/><i>/error</i>"]
  end

  sp["SinglepickComponent<br/><i>quizzler-singlepick</i><br/>Reactive Forms"]
  spin["LoadingSpinnerComponent<br/>(standalone, currently unused)"]

  subgraph svc["services/ — providedIn: 'root'"]
    direction TB
    ss["SessionService"]
    qas["QuizAttemptService"]
    qs["QuestionService"]
  end

  ent["entities/<br/>QuizSession · QuizAttempt · Answer<br/>SinglePickQuestion · SingePickOption"]
  http["HttpClient"]
  api(["quizzler-api (REST)"])

  main --> cfg --> app
  cfg -.-> rts
  rts -.->|activates| routed
  app --> routed

  step -->|"child component"| sp

  sess -->|getSessionById| ss
  sess -->|createAttempt| qas
  step -->|"getAttempt · submitAnswer"| qas
  sp   -->|getSinglePickQuestionById| qs

  ss & qas & qs --> http --> api
  ss & qas & qs -.->|"maps to"| ent

  classDef comp fill:#e0f2fe,stroke:#0284c7,color:#0c4a6e;
  classDef service fill:#ede9fe,stroke:#7c3aed,color:#4c1d95;
  classDef ext fill:#f1f5f9,stroke:#64748b,color:#334155;
  classDef unused fill:#f8fafc,stroke:#cbd5e1,color:#94a3b8,stroke-dasharray: 4 3;
  class app,sess,step,fin,err,sp comp;
  class ss,qas,qs service;
  class http,api,ent,main,cfg,rts ext;
  class spin unused;
```

| Building block | Responsibility |
| -------------- | -------------- |
| `AppComponent` | Application shell; hosts the `<router-outlet>`. Holds no quiz state. |
| `QuizSessionComponent` | Landing page for a session. Loads the session (`SessionService`), renders "not found" for the default session, and on *Start Quiz* creates an attempt (`QuizAttemptService`) and navigates to the first question. |
| `QuizAttemptStepComponent` | **Controller of one quiz step.** Owns the answer state (`selectedOptionId`, `correctOption`, `isCorrect`, `isSubmitEnabled`), the question sequence of the attempt, the unified *Submit / Next* button and all navigation (next question or final step). |
| `SinglepickComponent` | Renders one single-pick question and captures the selection via a Reactive Form. Loads the question itself, reports validity upwards, and applies the `selected` / `correct` / `false` highlighting once evaluated. Knows nothing about attempts, navigation or submission. |
| `QuizAttemptStepFinalComponent` | Completion page of an attempt; purely presentational, reads its ids from the route. |
| `ErrorComponent` | Generic error page; every failing service call routes here. |
| `LoadingSpinnerComponent` | Standalone spinner, not referenced by any template yet (the session page renders a plain "Loading…" text instead). |
| `services/` | Thin HTTP facades (`SessionService`, `QuizAttemptService`, `QuestionService`), root-provided and stateless. |
| `entities/` | Plain data classes shared as HTTP response types and view models. |

**Communication between attempt step and question component**

The parent/child contract deliberately mixes two mechanisms:

| Direction | Mechanism | Members |
| --------- | --------- | ------- |
| Parent → child | `input()` (read-only) | `questionId`, `correctOption` |
| Child → parent | `output()` | `isSubmitEnabled` |
| Child → parent | **shared `WritableSignal` passed as input** | `selectedOptionId`, `isCorrect` |

Passing writable signals down (instead of a second `output()`) lets the child
push the current selection and the correctness verdict into the parent's state
without an event round-trip, at the price of the child writing into state it
does not own. This is the one place in the frontend where the
"data down / events up" rule is broken — it should be revisited when a second
question type is added and the contract has to be generalised.

### quizzler-api (`com.quizzler.api`)

Classic layered Spring Boot application (controller → service → repository → domain).

```mermaid
flowchart TB
  qc["controller/<br/>Question · QuizSession · QuizAttempt · SessionDashboard"]
  qs["service/<br/>Question · Answer · QuizAttempt · QuizSession · SessionDashboard"]
  qr["repository/ (Spring Data JPA)"]
  qd["domain/ (entities: Question, SinglePickQuestion, QuizSession, QuizAttempt, ...)"]
  qcfg["config/WebConfig (CORS)"]
  qb["bootstrap/SeedDataInitializer"]
  qdto["dto/ (wire models)"]

  qc --> qs --> qr --> qd
  qc -.-> qdto
  qs -.-> qcfg
  qb -.-> qr
```

| Component | Responsibility |
| --------- | -------------- |
| `controller/` | REST endpoints (questions, sessions, attempts, session dashboard). Maps to/from DTOs only. `SessionDashboardController` is the trainer-facing one and the surface REQ_8 has to protect. |
| `service/` | Business logic; validates ownership and maps domain entities to DTOs. `SessionDashboardService` owns the counting rules of REQ_5 (latest answer per attempt, all-or-nothing correctness, per-option picks). |
| `repository/` | `JpaRepository` interfaces over the domain entities. |
| `domain/` | JPA entities; `Question` is abstract (JOINED inheritance) with `SinglePickQuestion`. |
| `dto/` | Wire-format types; `SinglePickQuestionDto` deliberately omits `correctOptionId`. The `Dashboard*` types are the exception: they carry the solution on purpose and are served only through the trainer dashboard. |
| `config/` | `WebConfig` (CORS). |
| `bootstrap/` | `SeedDataInitializer` — idempotent seed data on first startup. |

### quizzler-db (PostgreSQL schema)

The database is not an application building block of its own — it is the
persistence structure *inside* `quizzler-api` and therefore documented here at
level 2 (the deployment of the PostgreSQL instance is described in the
Deployment View).

The schema is not hand written and there is no migration tool: Hibernate derives
it from the JPA entities in `domain/` and applies it with
`spring.jpa.hibernate.ddl-auto=update`. The ER model below is therefore a
projection of the domain model, not an independently designed one — the entities
are the source of truth.

```mermaid
erDiagram
  quiz_specification            ||--o{ quiz_specification_question : "lists"
  quiz_specification            ||--o{ quiz_session               : "is instantiated as"
  quiz_session                  ||--o{ quiz_attempt               : "is played as"
  quiz_attempt                  ||--o{ answer                     : "collects"
  answer                        ||--o{ answer_selected_option     : "holds"
  question                      ||--o{ question_option            : "offers"

  quiz_specification_question   }o..|| question                   : "references (no FK)"
  answer                        }o..|| question                   : "answers (no FK)"
  answer_selected_option        }o..|| question_option            : "references (no FK)"

  quiz_specification {
    bigint id PK
  }

  quiz_specification_question {
    bigint quiz_specification_id FK "owner"
    int    position              "0-based order of the question in the quiz"
    bigint question_id           "soft reference to question.id"
  }

  question {
    bigint  id                PK
    varchar type              "discriminator: SINGLE_PICK | MULTI_PICK | DECISION"
    varchar title             "not null"
    varchar text              "not null, len 2000"
    varchar positive_category "DECISION only: label of the category of the CORRECT options"
    varchar negative_category "DECISION only: label of the category of all other options"
  }

  question_option {
    bigint   id          PK
    bigint   question_id FK "not null"
    varchar  text        "not null, len 1000"
    smallint state       "0 = INCORRECT, 1 = CORRECT"
  }

  quiz_session {
    bigint  id                    PK
    varchar public_id             UK "id used in URLs and by the API"
    bigint  quiz_specification_id FK "not null"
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
    bigint answer_id FK "owner"
    bigint option_id    "soft reference to question_option.id"
  }
```

| Table | Purpose |
| ----- | ------- |
| `quiz_specification` | The reusable definition of a quiz: which questions, in which order. Holds no state of a run. |
| `quiz_specification_question` | Collection table of the specification; `position` fixes the question order. |
| `question` | All question types in one table (`SINGLE_TABLE` inheritance); `type` is the discriminator. The only subtype-specific columns are the two category labels of a decision question, null for every other type. |
| `question_option` | The options of a question. `state` carries the correctness — it is stored as an explicit numeric code so further states can be added without reinterpreting existing rows. |
| `quiz_session` | A quiz specification handed out to participants under a `public_id`. |
| `quiz_attempt` | One participant's run through a session, addressed by its own `public_id`. |
| `answer` | One submission for one question of an attempt, with its timestamp. |
| `answer_selected_option` | The options selected in that submission. |

**Two ids per session and attempt.** `quiz_session` and `quiz_attempt` carry a
technical `id` and an externally visible `public_id`. Only the `public_id`
appears in URLs and in the API, so the sequential primary keys are never
exposed and cannot be enumerated by guessing.

**Soft references.** Three references are plain `bigint` columns without a
foreign key constraint: `quiz_specification_question.question_id`,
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



**Contents.**

The runtime view describes concrete behavior and interactions of the
system’s building blocks in form of scenarios from the following areas:

-   important use cases or features: how do building blocks execute
    them?

-   interactions at critical external interfaces: how do building blocks
    cooperate with users and neighboring systems?

-   operation and administration: launch, start-up, stop

-   error and exception scenarios

Remark: The main criterion for the choice of possible scenarios
(sequences, workflows) is their **architectural relevance**. It is
**not** important to describe a large number of scenarios. You should
rather document a representative selection.

**Motivation.**

You should understand how (instances of) building blocks of your system
perform their job and communicate at runtime. You will mainly capture
scenarios in your documentation to communicate your architecture to
stakeholders that are less willing or able to read and understand the
static models (building block view, deployment view).

**Form.**

There are many notations for describing scenarios, e.g.

-   numbered list of steps (in natural language)

-   activity diagrams or flow charts

-   sequence diagrams

-   BPMN or EPCs (event process chains)

-   state machines

-   …

Scenarios
---------

### Scenario 1 — Answering a question (QuizAttemptStepComponent ↔ SinglepickComponent)

Architecturally the most relevant frontend scenario: it shows the split of
responsibilities between the *step controller* (state, submission, navigation)
and the *question component* (rendering, selection, validity), and how the two
signal-based directions of the contract are used.

```mermaid
sequenceDiagram
    autonumber
    actor U as Participant
    participant R as Router
    participant Step as QuizAttemptStepComponent
    participant SP as SinglepickComponent
    participant QAS as QuizAttemptService
    participant QS as QuestionService
    participant API as quizzler-api

    Note over R,Step: activation of …/attempt/:attemptId/question/:questionId

    R->>Step: activate (route params)
    activate Step
    Step->>QAS: getAttempt(sessionId, attemptId)
    QAS->>API: GET /session/{s}/attempt/{a}
    API-->>QAS: QuizAttemptDto
    QAS-->>Step: QuizAttempt
    Step->>Step: questionIds.set(attempt.questionIds)

    Step->>SP: render [questionId] [correctOption]<br/>[selectedOptionId] [isCorrect] (isSubmitEnabled)
    activate SP
    SP->>QS: getSinglePickQuestionById(questionId)
    QS->>API: GET /question/{id}
    API-->>QS: SinglePickQuestionDto (no correctOptionId)
    QS-->>SP: SinglePickQuestion
    SP-->>U: render title, text, options

    U->>SP: select option
    SP->>Step: selectedOptionId.update(id)
    Note right of SP: written through the shared WritableSignal
    SP->>Step: isSubmitEnabled.emit(true)
    Note right of SP: form status VALID
    Step-->>U: enable "Submit" button
    deactivate SP

    U->>Step: click "Submit"
    Step->>QAS: submitAnswer(sessionId, attemptId, questionId, selectedOptionId)
    QAS->>API: POST /session/{s}/attempt/{a}/answer
    API-->>QAS: AnswerDto (incl. correctOptionId)
    QAS-->>Step: Answer
    Step->>Step: correctOption.set(answer.correctOptionId)

    activate SP
    Step->>SP: [correctOption] changed
    SP->>SP: isEvaluated() → true
    SP->>Step: isCorrect.update(true) if selected == correct
    SP-->>U: highlight correct/false, disable radios
    deactivate SP
    Step-->>U: button becomes "✓ Next" / "✗ Next"

    U->>Step: click "Next"
    alt further question in attempt
        Step->>Step: reset correctOption, isCorrect,<br/>selectedOptionId, isSubmitEnabled
        Step->>Step: questionId.set(nextQuestionId)
        Step->>R: navigate(…/question/{next})
        Note over Step,SP: the component instance is reused —<br/>the questionId signal, not ngOnInit,<br/>triggers the reload in the child
        Step->>SP: [questionId] changed → reload question
    else no further question
        Step->>R: navigate(…/attempt/{attemptId})
        Note right of R: QuizAttemptStepFinalComponent
    end
    deactivate Step
```

**Notes on the scenario**

- The correct answer never reaches the client before submission: `GET /question/{id}`
  returns a DTO without `correctOptionId`; it is only part of the answer response.
- Every failing service call is handled identically (`catchError` → log →
  navigate to `/error`), so there is no partial-failure UI in this iteration.
- The question reload after *Next* is driven by
  `toObservable(questionId) → switchMap(...)` in the child, not by component
  re-creation — Angular reuses the routed component instance when only a route
  parameter changes.
- Because the child's form keeps its previous value across the step change, the
  *Submit* button stays disabled until the participant makes a new selection
  (the form status only re-emits on change). This works, but it is an implicit
  dependency between the parent's state reset and the child's form state.

Deployment View 
===============

Infrastructure Level 1 
----------------------

Describe (usually in a combination of diagrams, tables, and text):

-   the distribution of your system to multiple locations, environments,
    computers, processors, .. as well as the physical connections
    between them

-   important justification or motivation for this deployment structure

-   Quality and/or performance features of the infrastructure

-   the mapping of software artifacts to elements of the infrastructure

For multiple environments or alternative deployments please copy that
section of arc42 for all relevant environments.

**Environment: KIND (local single-node Kubernetes)**

The deployment artifacts live in `kind-deployment/`. The whole system runs on a
single-node KIND cluster (one Docker container acting as the Kubernetes node),
fronted by an nginx ingress and reachable from the developer host through
host-port mappings.

```mermaid
flowchart TB
    browser["Web browser<br/>resolves *.localhost &rarr; 127.0.0.1"]
    tools["Management tools<br/>psql &middot; DBeaver"]

    subgraph host["Developer host &mdash; localhost"]
        h80["TCP :80"]
        h5432["TCP :5432"]
    end

    subgraph node["KIND node &middot; Docker container quizzler-control-plane &middot; single control-plane node"]
        direction TB

        subgraph nsing["namespace: ingress-nginx"]
            ctrl["ingress-nginx-controller<br/>Deployment x1 &middot; hostPort 80/443"]
        end

        subgraph nsq["namespace: quizzler"]
            qui["quizzler-ui<br/>Deployment x2 &middot; nginx :80"]
            qapi["quizzler-api<br/>Deployment x2 &middot; Spring Boot :8080"]
            qdb[("quizzler-db<br/>Deployment x1 &middot; PostgreSQL :5432<br/>PVC quizzler-db-data")]
        end
    end

    browser -->|HTTP| h80
    tools --> h5432

    h80 --> ctrl
    ctrl -->|"Host: quizzler.localhost"| qui
    ctrl -->|"Host: api.quizzler.localhost"| qapi

    h5432 -->|"NodePort 30432"| qdb

    qapi -->|JDBC| qdb

    classDef infra fill:#eef2ff,stroke:#8899cc;
    classDef app fill:#eefaee,stroke:#88aa88;
    class ctrl,qdb infra;
    class qui,qapi app;
```

Motivation

:   A KIND cluster reproduces a realistic Kubernetes topology (namespaces,
    Deployments, Services, ingress, NodePort) on a single developer machine, so
    rolling updates and the two-replica-per-pod layout can be exercised without
    cloud infrastructure. The application is isolated in its own `quizzler`
    namespace to keep ownership and blast radius clear. Browser-facing traffic
    enters through one nginx ingress on port 80 using host-based rules, while
    east-west calls use in-cluster service DNS.

Quality and/or Performance Features

:   Every application pod runs **two replicas** (`*-ui`, `*-api`) for rolling,
    zero-downtime updates; the stateful PostgreSQL pod runs a **single** replica
    bound to a `ReadWriteOnce` PVC so data survives pod restarts. A host-port
    mapping exposes the database (5432) on localhost for management tooling. The
    deployment is driven by a unique, content-distinguishing image tag per
    `deploy.sh` run, so `kubectl apply` rolls pods only when an image actually
    changed.

Mapping of Building Blocks to Infrastructure

:   | Building block | Namespace | Workload | Replicas | Reached via |
    |----------------|-----------|----------|----------|-------------|
    | quizzler-ui  | quizzler  | Deployment (nginx) | 2 | ingress `quizzler.localhost` |
    | quizzler-api | quizzler  | Deployment (Spring Boot) | 2 | ingress `api.quizzler.localhost` |
    | quizzler-db  | quizzler  | Deployment (PostgreSQL) + PVC | 1 | ClusterIP DNS; host `localhost:5432` (NodePort 30432) |
    | ingress controller | ingress-nginx | Deployment (hostPort 80/443) | 1 | host `localhost:80` |

**Environment: Docker Compose (local whole-system bring-up)**

Defined in the top-level `docker-compose.yml`. The entire system — the Angular
frontend, the backend API and its PostgreSQL database — runs as containers on a
single Docker bridge network. Every container is published on `localhost` so the
hard-coded `localhost` URLs baked into the Angular bundle resolve unchanged. This
is the "first testing step" toward the KIND deployment above.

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

:   Each service runs as a **single** container (no replicas — high availability
    is the KIND environment's concern). A named **volume** persists the database
    across restarts, and `quizzler-api`'s idempotent `SeedDataInitializer` seeds
    `quizzler-db` on first healthy startup.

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
| Session | A quiz specification handed out to quizzers under a public id, optionally with a name. Its label is the name, or the public id when it has none. |
| Attempt | One quizzer's run through a session, addressed by its own public id. Completed when every question of the specification has an answer. |
| Answer | One submission of selected option ids for one question of an attempt. Append-only; the most recent answer per attempt and question counts. |
| Session catalogue | The trainer's searchable list of all sessions (REQ_7). |
| Invitation | Label and question count of the session a trainer publishes to the quizzers (REQ_9). |
| Dashboard | The trainer's statistics of a session: attempt figures, and per-question and per-option figures (REQ_5). |

*Model.* Entities `QuizSpecification`, `QuizSession`, `QuizAttempt` and `Answer`. Tables: `quiz_specification`, `quiz_specification_question`, `quiz_session`, `quiz_attempt`, `answer`, `answer_selected_option`.

***Relationship between the contexts***

- *questions* is upstream and *session* is downstream. Dependencies point from session to questions only; questions never depends on session.
- Session references questions and options **by id only**, never through an association to a question entity. In the schema, the boundary consists exactly of the soft references without a foreign key: `quiz_specification_question.question_id`, `answer.question_id` and `answer_selected_option.option_id`.
- Session conforms to the question types of questions: `QuestionType` appears in its wire formats (`QuestionDescriptorDto`, `DashboardQuestionDto`).
- Session needs question data in three places:
  - `AnswerService` needs the solution of the answered question, which it returns with every submitted answer.
  - `QuizAttemptService` needs the id and type of every question of the specification.
  - `SessionDashboardService` needs title, text, type, category labels and the options including their state.
- `SeedDataInitializer` creates data of both contexts from the same seed files and `WebConfig` configures the web layer as a whole, so both belong to neither context.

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

- Foreign Key not generated on quiz_attempt to session. 
- QuizAttemptController -> rename publicId to sessionId for better readability
- Foreign Key not generated on answer to attempt
- Transactional annotation on QuizAttemptService are only necessary for test run against h2
- **Pending schema migration:** `QuizAttempt.questionId` was removed (the attempt's position is derived from its answers, see *Design Decisions*), but `spring.jpa.hibernate.ddl-auto=update` never drops columns. Any database provisioned before that change still carries `quiz_attempt.question_id NOT NULL`, and inserting a new attempt violates it. Run `ALTER TABLE quiz_attempt DROP COLUMN question_id;` against every existing instance (the docker-compose volume `quizzler-db-data` and the KIND PVC). Fresh databases are unaffected, and the test suite cannot catch this because it runs `create-drop` on H2.

Glossary 
========

| Term                              | Definition                        |
| --------------------------------- | --------------------------------- |
| Participant                           | A person that participates to a quizz in answering questions              |
| Quizz                             | A sequence of questions           |
| Quizzrun                          | A run through the questions of a quizz                  |



