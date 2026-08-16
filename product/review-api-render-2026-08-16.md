# Code Review — quizzler-api (Spring Boot), Render deployment readiness

**Date:** 2026-08-16
**Scope:** `api/quizzler` — the Spring Boot backend, reviewed against what
[Render](https://render.com) requires of a Docker web service
**Branch:** `main` (at `7be694d`)

## How this review was verified

| Check | Result |
| ----- | ------ |
| Static reading of `api/quizzler/src/main` | Complete — all controllers, services, domain, config, bootstrap |
| Existing deployment descriptors | `Dockerfile`, `docker-compose.yml`, `kind-deployment/quizzler/20-api.yaml` read for comparison |
| Render platform constraints | Confirmed against the current Render docs (see *Sources* at the end), not from memory |
| Build / test run | **Not performed** — no code was changed, so nothing was re-run |

Nothing here was reproduced against a live Render service. The blockers are
derived from the documented Render contract compared against the committed
configuration; findings 6 and 7 are read off the code paths directly.

## Verdict

The backend is well layered and the container story is already half-solved — the
`Dockerfile` is multi-stage, runs unprivileged, and externalises the datasource
and CORS origin through environment variables that the KIND deployment already
proves work. Nothing about the architecture fights a Render deployment.

But it will **not start** on Render as committed. Two configuration blockers
(port, datasource URL format) stop the service coming up at all, and two more
(CORS origin, the UI's build-time API URL) stop the two halves talking to each
other once it does.

Separately, going from `localhost` to a public URL changes the threat model, and
one endpoint does not survive that change: **the answer key for the whole iSAQB
question collection can be extracted by anyone with the URL** (finding 6).

---

## Blockers — the service will not come up

### 1. Hardcoded `server.port=8080`

**Severity:** blocker · **File:** `src/main/resources/application.properties:1`

Render assigns the listening port through the `PORT` environment variable
(default `10000`) and forwards inbound requests there. The application ignores
`PORT` and binds 8080 unconditionally.

```properties
server.port=${PORT:8080}
```

That is the whole fix. Spring Boot already binds `0.0.0.0` when
`server.address` is unset, so no other change is needed, and the `:8080`
fallback keeps `docker-compose.yml` and the KIND manifests working untouched.

The no-code alternative is to set `PORT=8080` in the Render service environment.
The placeholder is preferable — it survives Render changing its default and
documents the dependency in the repo instead of in a dashboard.

### 2. Render's `DATABASE_URL` is not a JDBC URL

**Severity:** blocker

Render exposes a Postgres instance as:

```
postgresql://user:password@host:5432/dbname
```

Spring Boot 2.7 cannot consume that. There is no Heroku-style URL parsing in
Boot, and Hikari rejects it at startup with *"Driver claims to not accept
jdbcUrl"*. Wiring Render's `DATABASE_URL` straight into `SPRING_DATASOURCE_URL`
— the obvious move, and what the compose file's shape invites — fails.

Set the three properties explicitly from the database's **Internal** connection
details (same region ⇒ private network, no TLS needed):

```
SPRING_DATASOURCE_URL=jdbc:postgresql://<internal-host>:5432/<db>
SPRING_DATASOURCE_USERNAME=<user>
SPRING_DATASOURCE_PASSWORD=<password>
```

If the **External** host is ever used instead, append `?sslmode=require` —
external connections to Render Postgres are TLS-mandatory (TLS 1.2+).

### 3. CORS rejects the deployed UI

**Severity:** blocker · **File:** `src/main/java/com/quizzler/api/config/WebConfig.java:14`

```java
@Value("${cors.allowed-origins:http://localhost:4200,http://quizzler.localhost}")
```

Neither default matches a Render origin. Set:

```
CORS_ALLOWED_ORIGINS=https://<your-ui>.onrender.com
```

No code change is required for this to bind — Spring Boot's
`SystemEnvironmentPropertySource` relaxed-binds `CORS_ALLOWED_ORIGINS` onto
`cors.allowed-origins` even for `@Value`, and the KIND deployment already relies
on exactly that. But it *must* be set, or every browser call fails.

One caveat: `.allowedOrigins()` is exact-match, so Render's PR preview
environments (each on its own generated hostname) will be blocked. If previews
matter, switch to:

```java
.allowedOriginPatterns("https://*.onrender.com")
```

### 4. The UI bakes the API URL in at build time

**Severity:** blocker · **Files:** `ui/quizzler/src/environments/`

Only `environment.ts` (`http://localhost:8080`) and `environment.kind.ts`
(`http://api.quizzler.localhost`) exist. A Render deployment needs a third
environment file plus a matching `angular.json` build configuration pointing at
the API's public origin.

Note also that both halves must be HTTPS. A Render-hosted HTTPS frontend calling
an `http://` API is blocked as mixed content — not an issue if both live on
Render, but it rules out pointing the deployed UI at a local API.

**Deploy the UI as a Render Static Site, not a web service.** Static sites are
free, do not spin down, and do not consume the shared 750 instance-hours. This
also fixes the origin used in finding 3.

---

## Should fix before the API is publicly reachable

### 5. No health endpoint

**Severity:** medium

There is no `spring-boot-starter-actuator` dependency (`pom.xml:24-56`) and no
controller mapped to `/`, so the application answers 404 on every path Render
would naturally probe. Render's health check path therefore has nothing to point
at, and deploys fall back to a bare port-open check — which reports healthy
while Spring is still wiring the context.

Add the actuator starter and set the Render health check path to
`/actuator/health`. This is also the prerequisite for zero-downtime deploys,
which the KIND manifest already takes seriously
(`kind-deployment/quizzler/20-api.yaml:50-59` — though those probes are
`tcpSocket` and have the same weakness).

### 6. The answer key is extractable

**Severity:** high (public deployment) · **File:** `src/main/java/com/quizzler/api/service/AnswerService.java:34-49`

```java
Question question = questionRepository.findById(submission.getQuestionId())
        .orElseThrow(...);
...
return toDto(answerRepository.save(answer), question.getCorrectOptionIds());
```

`submitAnswer` resolves the question by the **client-supplied id** and never
checks that it belongs to the attempt's specification. The controller
(`controller/QuizAttemptController.java:43-47`) accepts `sessionId` as a path
variable and then drops it — unlike `getAttempt`, which does validate the
session↔attempt link (`service/QuizAttemptService.java:65-68`).

Every response carries `correctOptionIds`. So the extraction is:

1. `POST /session/{any known session}/attempt` — one attempt.
2. `POST .../answer` with `questionId = 1, 2, 3, …` and any junk selection.
3. Read `correctOptionIds` off each response.

That dumps the correct answers for the entire seeded iSAQB collection without
answering a single question. On `localhost` this was theoretical. On a public
URL handed to workshop participants, it is a one-liner.

There is no repeat-submission guard either — the same question can be answered
unlimited times, each attempt returning the answer.

**Fix:** resolve the question through `attempt.getSession().getSpecification()`
and 404 when the id is not part of it; reject a second answer for a question
already answered in that attempt.

### 7. Unauthenticated write endpoints, no rate limiting

**Severity:** medium (public deployment)

`POST /session`, `POST /session/{id}/attempt` and `POST .../answer` each insert
rows on every call, with no authentication and no throttling, against a **1 GB**
free database that **has no backups**.

`POST /session` (`controller/QuizSessionController.java:23-27`) is not used by
the UI at all — `ui/quizzler/src/app/services/quiz-sessionservice.ts` only issues
a GET. It is a publicly writable endpoint with no client. Remove it or gate it.

### 8. Database credentials committed

**Severity:** low · **File:** `src/main/resources/application.properties:4-5`

`quizzler` / `quizzler` are in git history. They are overridden in every real
deployment, so this is not an exposure of the Render database — but consider
dropping the defaults entirely so that a misconfigured deploy fails fast at
startup instead of retrying against wrong credentials.

---

## Free-tier characteristics worth planning around

### Schema management vs. the 30-day database expiry

`spring.jpa.hibernate.ddl-auto=update` (`application.properties:8`) works here,
but it cannot perform destructive migrations and drifts silently from the entity
model.

That interacts with a Render constraint in a way that happens to be benign for
now: **free Postgres databases expire 30 days after creation** (14 further days
to upgrade before deletion), and `SeedDataInitializer` re-seeds any empty
database idempotently. So each cycle effectively rebuilds clean. Fine for a
workshop demo; introduce Flyway before anything is expected to persist — and
note that quiz attempts and submitted answers are exactly the data that would be
lost.

Only one free database is permitted per workspace.

### Cold starts

Free web services spin down after 15 minutes without inbound traffic, and Render
quotes roughly one minute to spin back up. JVM startup, Spring context wiring and
the seed-data existence checks land on top of that.

A participant opening a quiz link against a cold service waits well over a
minute. This is the strongest argument for a paid instance if the deployment is
used live in a workshop rather than demoed on request.

### Memory

512 MB per free instance. The JVM's default `MaxRAMPercentage` of 25% yields a
~128 MB heap, which Spring Boot 2.7 + Hibernate + Tomcat should fit — but the
margin against non-heap usage is thin. If the instance gets OOM-killed, set:

```
JAVA_TOOL_OPTIONS=-XX:MaxRAMPercentage=70.0
```

The `Dockerfile` currently passes no JVM flags and no `JAVA_OPTS` passthrough
(`Dockerfile:26`), so the environment variable is the available lever.

### The Dockerfile is otherwise Render-ready

`api/quizzler/Dockerfile` needs no changes: multi-stage, dependency layer cached
ahead of sources, unprivileged runtime user, and the `COPY --from=build
/workspace/target/*.jar` glob matches exactly one file (the Spring Boot plugin's
`.jar.original` does not collide).

Render service settings:

| Setting | Value |
| ------- | ----- |
| Root Directory | `api/quizzler` |
| Dockerfile Path | `api/quizzler/Dockerfile` |
| Health Check Path | `/actuator/health` (after finding 5) |

### Startup is fail-closed on seed data

`bootstrap/SeedDataInitializer.java:119-121` rethrows an `IOException` as a
`RuntimeException`, so malformed `isaqb-questions.json` fails the deploy rather
than starting a degraded service. That is the right behaviour — worth knowing
that this is what a failed Render deploy means if the seed JSON is ever edited.

`quiz_session.public_id` carries a unique constraint
(`domain/QuizSession.java:21`), so the check-then-act in the seeder cannot
produce duplicates even if two instances ever start concurrently. Free tier is
single-instance anyway.

---

## Smaller items

- `AnswerService.submitAnswer` lacks `@Transactional`, while every other service method has it (`QuizSessionService`, `QuizAttemptService`). No defect today — `Question.options` is `FetchType.EAGER` (`domain/Question.java:38`) so `open-in-view=false` does not bite — but the save and the read run in separate transactions for no stated reason.
- No request size or payload limits are configured. Boot defaults are sane; noting only that nothing is hardened beyond them.
- `.dockerignore` does not exclude `src/test`, so test sources ship into the build context. Harmless, marginally slower builds.
- Hikari's default max pool of 10 is comfortably under Render's free Postgres connection limit for a single instance — no tuning needed unless the service is scaled.

---

## Suggested sequencing

1. **Make it boot** — findings 1–4: the `PORT` placeholder, the three datasource variables, `CORS_ALLOWED_ORIGINS`, and a Render environment file plus `angular.json` configuration for the UI.
2. **Make it safe to publish** — finding 6 first (validate the question against the attempt's specification), then 7 and 5.
3. **Make it operable** — actuator health check wired into Render, `JAVA_TOOL_OPTIONS` if memory bites, Flyway if the data is meant to outlive 30 days.

Steps 1 and 2 should land together. Step 1 alone produces a working, publicly
reachable service whose answer key can be dumped in three requests.

---

## Sources

- [Render — Web Services](https://render.com/docs/web-services) (port binding, `PORT`, Docker services)
- [Render — Free Tier](https://render.com/docs/free) (spin-down, instance hours, Postgres expiry and storage)
- [Render — Creating and Connecting to Postgres](https://render.com/docs/postgresql-creating-connecting) (internal vs. external URL format, TLS)
