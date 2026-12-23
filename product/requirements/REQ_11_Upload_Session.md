# REQ_11 Upload Session

The user can upload / import quiz session over the Ui in the session-dashboard component. 
On the top of the session list a plus button is offered that opens a file dialogue. The user can select a file that contains the session with it's questions.
The JSON has to fulfill following schema definition: [session-upload.schema.json](../../api/quizzler/src/main/resources/session-upload.schema.json)

## Import behavior
+ The file can contain several sessions. It is validated completely before anything is stored.
+ The import is idempotent: uploading the same file repeatedly leads to the same sessions and questions as uploading it once.
+ A session is identified by its `sessionId`. If it already exists, this is not an error: its name and questions are replaced by those in the file, even if the session already has attempts. Unchanged questions are kept, including their recorded answers.
+ If the import is interrupted, the stored state may differ from the file. Uploading the same file again completes the import.
+ A session is never visible with only a part of its questions.
+ On success the api returns 200 and the session list is refreshed.

## Error cases
+ If the file is no valid JSON, the UI reports the line at which reading failed and sends nothing to the api.
+ If the sessions violate the specified format, the api returns 400. For every violation the response contains the location as a JSON path, for example `$[0].questions[2]`, and the violated rule.
+ Wrong data types, unknown properties and unknown question types are reported one at a time, because the api stops reading at the first one. All other violations of the format are reported together.
+ The api also returns 400 for rules the JSON schema cannot express: every entry of `correctOptions` has to appear in `options`, and `sessionId` and `name` have to be unique within the import, and a session must not contain the same question twice. These violations are reported in the same way.
+ If a name is already used by a session with a **different** `sessionId`, the api returns 409 ([REQ_10](REQ_10_Make_Session_Name_Unique.md)). An existing `sessionId` never leads to 409. The name is reported in the same way.
+ The UI shows line number, location and rule of every violation, so that the user knows what needs to be changed in the file. The line number is the line at which the violating element starts. If a required property is missing, that is the start of the object it is missing from.
+ If the import fails while storing, the user is told that it may be incomplete and that the same file can be uploaded again.

## Architecture
The api offers an interface for sessions, not for files: it accepts a body in the specified JSON format and knows neither the file nor its lines. The UI reads the file, sends its content and determines the line number from the location the api reports. Validating the sessions is up to the api alone, because it can also be called without the UI.

The contract of the interface is the type `SessionImportDto` with its validation constraints. The JSON schema documents the same contract for the authors of session files, for example for checking a file in an editor. The api does not use it. An automated test ensures that both accept and reject the same examples.

The *session* context coordinates the import and creates the questions through the published interface of the *questions* context. No transaction spans both contexts; consistency is reached by repeating the idempotent import. See the ADR "a session upload is an idempotent import" in the [architecture documentation](../architecture/Arc42%20Template%20in%20Markdown.md).
