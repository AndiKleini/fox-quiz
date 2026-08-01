Introduction and Goals
======================

The tool is intended to run a quizz with multiple participants (quizzers).

The moderator can guide and synchronize multiple quizzers through a quizz by enabling questions step by step.
This way all quizzlers are working on the same question simultaniously and if and only if the moderator enables the next question for all of them, they can proceed together with the quizz. 

Requirements Overview
---------------------

-   The quizzers have to join a quizz
-   The moderator navigates through the questions
-   Whenever a participant submits an answer the evaluation is displayed as response to the participant
-   The moderator gets a statistic that shows the distribution of selected answers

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

| Role/Name   | Contact                   | Expectations              |
| ----------- | ------------------------- | ------------------------- |
| Trainer / Andreas Kleinbichler    | AndiKleini                  | *&lt;Wants to check whether all participants share a common understanding of the topics.&gt;   |
| ...     | ...                 | ...   |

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
  Person(moderator, "Moderator", "Navigates through a quiz")
  Person(author, "Author", "Creates questions")

  System(quizzler, "Quiz App", "Provides an online quiz for participants")

  Rel(quizzer, quizzler, "Answers questions, receives feedback")
  Rel(author, quizzler, "Creates and maintains quiz")
  Rel(moderator, quizzler, "Navigates through a quiz")
```

Solution Strategy
=================

**Product iterations**

It is planned to deliver the product in iterations:

- ***Version 1:*** 
Users can enter a single quizzround and go through the questions on their own. After each submission the result is diplayed.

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

Level 2 — Internal Structure of the Backend
-------------------------------------------

### quizzler-api (`com.quizzler.api`)

Classic layered Spring Boot application (controller → service → repository → domain).

```mermaid
flowchart TB
  qc["controller/<br/>Question · QuizSession · QuizAttempt"]
  qs["service/<br/>Question · Answer · QuizAttempt · QuizSession"]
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
| `controller/` | REST endpoints (questions, sessions, attempts). Maps to/from DTOs only. |
| `service/` | Business logic; validates ownership and maps domain entities to DTOs. |
| `repository/` | `JpaRepository` interfaces over the domain entities. |
| `domain/` | JPA entities; `Question` is abstract (JOINED inheritance) with `SinglePickQuestion`. |
| `dto/` | Wire-format types; `SinglePickQuestionDto` deliberately omits `correctOptionId`. |
| `config/` | `WebConfig` (CORS). |
| `bootstrap/` | `SeedDataInitializer` — idempotent seed data on first startup. |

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

Is kept empty.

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
Having separate packages for entities representing the core business logic.
Implementing concrete use cases in separate packages.
The direction of dependency is use cases -> entities.

**Domain Model**

***Core domains***

***Domain question-bank*** 
The quiz domain is our code domain. It provides the questions and answers.
It contains following list of entities:
- question (can be a single pick, multiple pick or decision question, has one solution)
- evaluation (evaluates the provided answers of a question)
- solution (provides the solution to the question, solves one question)

***Domain quiz***
The quiz-run domain supports quizz runs by connection quizz, moderator and participants to a run.
It contains following entities:
- quizz (a quizz contains a collection of questions )
- quizzrun (represents a run of a quizz
- moderator
- participant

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
- *Opaque public identifiers in the API, never internal database ids*: every externally referenced entity carries an internal `@GeneratedValue` `id` used solely for relational mapping, and a separate unique `publicId` (a random `UUID`). URLs, request bodies and response bodies reference `publicId` only; the sequential `id` never crosses the boundary, which prevents resource enumeration.
- *Resource-oriented, hierarchical URLs that express ownership*: nested resources are nested in the path, e.g. `/session/{sessionId}/attempt/{attemptId}/answer`. The base path is declared once per controller with a class-level `@RequestMapping`; individual operations add only their sub-path.
- *Use HTTP verbs and status codes for their defined meaning*: resource creation is `POST` and answers `201 Created` (`@ResponseStatus(HttpStatus.CREATED)`); reads are `GET` returning `200`. Error conditions are signalled with the matching status code, not a `200` carrying an error payload.
- *Errors are raised as `ResponseStatusException` in the service layer*, with the appropriate status and a human-readable message: `404 NOT_FOUND` for a missing or wrong-typed resource, `409 CONFLICT` when the request conflicts with resource state (e.g. a session whose specification has no questions), and `403 FORBIDDEN` for an ownership violation.
- *Cross-resource integrity and authorization are enforced in the service before any mutation*: a child operation verifies its parent relationship rather than trusting client-supplied ids — e.g. an attempt must belong to the session named in the URL, and an answer must belong to the attempt it targets, each verified in the service with a `403` on mismatch.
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



