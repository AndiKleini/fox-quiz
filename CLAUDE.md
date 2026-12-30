# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.
`README.md` describes what Quizzler does and how to start it.

## Repo layout

- `ui/quizzler/`: Angular 18 frontend.
- `api/quizzler/`: Spring Boot 2.7.18 backend (Java 17, Maven, PostgreSQL, Flyway). **Stays on
  Spring Boot 2.x**, because the project mandates `javax.persistence` (no Jakarta).
- `product/`: `requirements.md` with one file per requirement in `requirements/`, `progress.md`
  with their status, and the arc42 document in `architecture/`.

Before implementing a requirement, read its `REQ_<n>` file. Before changing the structure, read the
building blocks, the cross-cutting concepts and the ADRs (*Design Decisions*) in the arc42 document.

## Frontend commands (run from `ui/quizzler/`)

- `npm install`: `package-lock.json` can be out of sync, so `npm ci` may fail.
- `npm start`: dev server at `http://localhost:4200/`
- `npm run build`: production build into `dist/quizzler`
- `npm test`: Jest. A single test: `npx jest path/to/file.spec.ts` or `npx jest -t "name pattern"`
- `npm run lint`

## Backend commands (run from `api/quizzler/`)

- `mvn spring-boot:run`: API at `http://localhost:8080`. Needs PostgreSQL on `localhost:5432`, e.g.
  `docker compose up quizzler-db` from the repository root.
- `mvn test`: runs on H2, no database needed. A single class: `mvn test -Dtest=ClassName`
- `mvn -DskipTests package`: build the jar.

`docker compose up --build` in the repository root starts everything.

## Frontend rules

- Standalone components, no NgModules. State is held in `signal`/`computed`; services return
  `Observable`.
- Component selectors: kebab-case with the prefix `quizzler-`. Directive selectors: camelCase with
  the prefix `quizzler`. Enforced by lint.
- Every presentational component and trainer view has a harness page under `/harness/*` that works
  without a backend.
- New trainer views need `trainerAccessGuard` on their route.

## Backend rules

- Two bounded contexts, `questions` and `session`, each with its own layers. `session` uses
  `questions` only through `questions.api`, translated in `session.acl`. `questions` never depends
  on `session`.
- Controllers return DTOs, never entities. The DTOs of a question never contain the solution.
- Services throw domain exceptions and know no HTTP status codes. An exception handler per
  controller maps them.
- **Every endpoint requires trainer access** unless its handler method is marked with
  `@PublicEndpoint`. A public one must also be added to the list in `TrainerAccessActiveTests`.
- Schema changes need a new Flyway script in `src/main/resources/db/migration`. Hibernate only
  validates the schema.
- A new question type needs a subclass of `Question` with its `@DiscriminatorValue`, a DTO, support
  in `QuestionFactory`, the import and `session-upload.schema.json`, and a question component in
  the UI.

## Content

Quiz questions in this repository must be written for it. Never add questions from iSAQB or other
third parties.

## Git workflow

The main branch is `main`. Commit messages start with a type, e.g. `feature:`, `fix:`, `refactor:`
or `document:`, optionally with the requirement: `feature(REQ_7): …`. When a requirement is
completed, update `product/progress.md` in the same commit.
