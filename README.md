# Quizzler

[![CI](https://github.com/AndiKleini/fox-quiz/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/AndiKleini/fox-quiz/actions/workflows/ci.yml)

Quizzler is a web application for anonymous quizzes in trainings and workshops. Participants join
by scanning a QR code and see the correct solution right after each answer. The trainer sees which
topics were understood and which need repeating.

<table>
  <tr>
    <th>1. Join</th>
    <th>2. Answer</th>
    <th>3. Evaluate</th>
  </tr>
  <tr>
    <td width="33%" valign="top"><a href="docs/screenshots/invitation.png"><img src="docs/screenshots/invitation.png" alt="Invitation page with the QR code and the link of a session"></a></td>
    <td width="33%" valign="top"><a href="docs/screenshots/question.png"><img src="docs/screenshots/question.png" alt="Answered decision question: four options are marked as correct, one as wrong"></a></td>
    <td width="33%" valign="top"><a href="docs/screenshots/dashboard.png"><img src="docs/screenshots/dashboard.png" alt="Trainer dashboard with the number of attempts and the correct and incorrect answers per question"></a></td>
  </tr>
  <tr>
    <td>Participants scan a QR code or open the link.</td>
    <td>They see right away what was correct.</td>
    <td>The trainer sees which topics need repeating.</td>
  </tr>
</table>

## Features

- **Join without an account:** participants open a link or scan a QR code.
- **Three question types:** single pick, multi pick and decision, where every option is assigned
  to one of two categories.
- **Immediate feedback:** the solution is shown after each answer.
- **Dashboard for trainers:** correct and incorrect answers per question, and how often each
  option was picked.
- **Your own questions:** sessions are uploaded as JSON files.
- **Optional access control:** a shared secret protects the trainer pages.

The user interface is partly in German and partly in English.

## Quick start

You need Docker with Docker Compose.

```
docker compose up --build
```

Then open http://localhost:4200/session-catalogue. The list contains two example sessions.
"Veröffentlichen" shows the QR code of a session, "Statistik" opens its dashboard.

The QR code contains the address in your browser. For participants to join from their phones, open
Quizzler under an address they can reach, not `localhost`.

## Trainer access

By default, everyone can open the trainer pages. For an instance others can reach, set a secret:

```
TRAINER_SECRET=<your-secret> docker compose up --build
```

Use only letters, digits, `-` and `_`. Trainers then set a cookie named `quizzler-trainer` with
this value in their browser, for the host of the API. Participants don't need it.

Anyone with a quiz link can see the solution of a question by answering it, so Quizzler is not
suited for real exams.

## Your own questions

Upload a JSON file with the **+** button in the session list:

```json
[
  {
    "sessionId": "refactoring-basics",
    "name": "Refactoring Basics",
    "questions": [
      {
        "type": "SINGLE_PICK",
        "title": "Refactoring",
        "text": "What does refactoring leave unchanged?",
        "options": ["The behaviour", "The structure of the code"],
        "correctOptions": ["The behaviour"]
      }
    ]
  }
]
```

The complete format is described in
[session-upload.schema.json](api/quizzler/src/main/resources/session-upload.schema.json).
Uploading a file again replaces the sessions with the same `sessionId`. If the file contains
errors, Quizzler shows the line and the violated rule, and imports nothing.

After uploading the example above, the session appears in the list:

<img src="docs/screenshots/upload.png" width="600" alt="Session list after the upload, with the message that Refactoring Basics was imported">

## Development

| Part | Technology | Start | Test |
|---|---|---|---|
| `ui/quizzler` | Angular 18 | `npm install`, `npm start` | `npm test` |
| `api/quizzler` | Spring Boot 2.7, Java 17 | `mvn spring-boot:run` | `mvn test` |

The API needs PostgreSQL on `localhost:5432`: `docker compose up quizzler-db`.

- [Requirements](product/requirements.md) and their [progress](product/progress.md)
- [Architecture documentation](product/architecture/Arc42%20Template%20in%20Markdown.md)

## License

Apache License 2.0, see [LICENSE](LICENSE). The architecture documentation is based on the
[arc42](https://arc42.org) template and licensed under CC BY-SA 4.0, see [NOTICE](NOTICE).
