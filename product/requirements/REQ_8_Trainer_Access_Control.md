# REQ_8 Trainer Access Control

The session dashboard ([REQ_5](REQ_5_Session_Dashboard.md)), the session list
([REQ_7](REQ_7_Find_And_Navigate_To_Statistics_Session.md)) and the upload of sessions
([REQ_11](REQ_11_Upload_Session.md)) are meant for trainers only. They disclose the correct solution
of every question and the list of all sessions and thereby all quiz links, and they change sessions.

This requirement separates trainers from quizzers. The access control is **optional**: a deployment
decides by configuration whether it is active. An instance that is publicly reachable should
activate it, a local or short-lived demo instance can go without.

## The two roles

* A **quizzer** is anonymous. They receive a link, start an attempt and answer questions. They never authenticate, and nothing about that flow changes.
* A **trainer** is whoever presents the trainer cookie. They see the dashboards, the question solutions and the session list, and they upload and publish sessions.

There is deliberately no per-quizzer identity and no per-trainer authorization beyond "is a trainer".
All trainers of an instance share one secret.

Behavior:

*Trainer cookie*

* A trainer is recognised by a cookie named `quizzler-trainer` whose value equals the secret configured for the API.
* The trainer sets the cookie **manually** in the browser, for example with its developer tools. There is no login page, no user account and no endpoint that issues the cookie.
* The cookie belongs to the host of the API, because the API is what checks it. The UI sends it along with its requests but never reads it, so it can be set as `HttpOnly`.
* Access ends when the trainer deletes the cookie, when the cookie expires, or when the configured secret is changed. There is no idle timeout and no logout.
* The secret never appears in an address, a response or a log.

*Optional activation*

* The secret is configured as an environment variable of the API. If it is missing or blank, the access control is inactive and every endpoint and every view is reachable without a cookie.
* On startup the API logs whether the access control is active, and as a warning if it is not. A forgotten secret leaves the instance open, so this must be noticeable.
* The UI needs no configuration of its own. The same build works with and without access control.

*Protected endpoints*

* The API enforces the access control. These endpoints stay public:
  * `GET /session/{publicId}`
  * `POST /session/{publicId}/attempt` and everything below it
  * `GET /question/{questionId}`
* **Every other endpoint requires the trainer cookie**, currently `GET /session`, `POST /session` and everything below `/session/{publicId}/dashboard`. An endpoint added later is therefore protected unless it is explicitly made public.
* A request to a protected endpoint without a valid cookie is answered with 401. The answer is the same whether or not the addressed session exists.
* The API offers a protected endpoint without any content that only tells whether the caller has trainer access. If the access control is inactive, it always confirms.

*Routing guard in the UI*

* A routing guard protects the trainer views: the session list, the dashboard and the publish view ([REQ_9](REQ_9_Publish_Session_To_Quizzers.md)). The views of the quizzers are not guarded.
* Before a trainer view is opened, the guard asks the API whether the caller has trainer access. It does not decide on its own, because the UI cannot read the cookie and does not know whether the access control is active.
* Without access the view is not opened and requests no data. Instead, a page says that trainer access is required. It does not reveal whether the addressed session exists.
* The address of the requested view is kept, so that reloading the page after setting the cookie opens it.
* If the API cannot be reached, the error page is shown instead. An outage must not look like missing access.
* If a request of an already opened trainer view is answered with 401, for example because the secret was changed, the same page is shown.
* The guard is a matter of usability, not of security: it can be bypassed in the browser. What it hides is protected by the API alone.

Acceptance Criteria:

*Access control active*

* A request to a protected endpoint without the cookie, or with a wrong value, is answered with 401 and contains no session, question, statistic or solution data.
* The answer for a non-existing session is indistinguishable from the one for an existing session.
* With the correct cookie the session list, the dashboard, the publish view and the upload work.
* Retrieving a session, creating an attempt, retrieving a question and submitting an answer work without the cookie.
* An endpoint that is not listed as public is protected.
* Opening a trainer view without the cookie shows the page about missing access and requests no protected data. After setting the cookie, reloading opens the requested view.

*Access control inactive*

* Without a configured secret, or with a blank one, all endpoints and views work without a cookie.
* The API logs a warning on startup that the access control is inactive.

*Routing guard*

* The guard protects every trainer view, also when it is opened directly by its address.
* The guard never blocks a view of the quizzers.
* An unreachable API leads to the error page, not to the page about missing access.

## Open points

* **UI and API on different domains.** Locally both run on `localhost`, so the browser sends the cookie. On Render they run on different subdomains of `onrender.com`, which browsers treat as different sites. The cookie then needs `SameSite=None; Secure`, and browsers that block third-party cookies do not send it at all. Serving both under one domain avoids this, for example by letting the static site forward the API requests. To be decided before the access control is used on Render.
* Whether existing quiz links should additionally become unguessable. Public ids such as `isaqb-all` are trivially guessable, so anyone can start an attempt on any session. That is acceptable while attempts are anonymous and carry no score, but it interacts with any future per-quizzer result.
* The public answer submission returns the solution of the submitted question. Whether that has to be restricted is covered by [REQ_12](REQ_12_Restrict_Answer_Submission.md) and not part of this requirement.
