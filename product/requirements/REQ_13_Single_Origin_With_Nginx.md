# REQ_13 Single Origin with nginx

The website and the API are reached under one and the same address. The nginx that already serves the
website also forwards the requests for the API, below the path `/api`.

This makes the trainer cookie of [REQ_8](REQ_8_Trainer_Access_Control.md) work on Render. There the
website and the API would otherwise run on different subdomains of `onrender.com`, which browsers
treat as different sites, and a browser that blocks third-party cookies would not send the cookie.
It also removes the address of the API from the build of the UI, so one build fits every deployment.

Behavior:

*Forwarding*

* nginx forwards every request below `/api/` to the API and removes that prefix: `/api/session` arrives there as `/session`. The paths of the API do not change.
* All other addresses belong to the website, as before. An address without a file leads to the Angular application, so that every view can be opened directly.
* An unknown address below `/api/` is answered by the API with 404 and never with the website.
* Method, query, body, cookies, status code and the content of an error response are passed on unchanged.
* An uploaded session file ([REQ_11](REQ_11_Upload_Session.md)) may be up to 5 MB in size. A larger one is rejected with 413.

*Configuration*

* The address of the API and the port nginx listens on are set by environment variables when the container starts. The defaults fit Docker Compose, so that `docker compose up` works without further settings.
* The API can also be addressed by HTTPS and a public host name, as on Render.
* nginx starts even if the API is not running yet, and it finds the API again after its network address has changed.

*UI*

* The UI addresses the API by the relative path `/api` in every environment. There is no longer a build per environment.
* The Angular development server (`npm start`) forwards `/api` to `http://localhost:8080`, so that development uses the same addresses.
* If an uploaded file is too large, the UI says so. It does not report the import as possibly incomplete, because nothing was imported.

*API*

* The UI no longer needs CORS. The API therefore allows no other origins by default; `CORS_ALLOWED_ORIGINS` can still allow some.
* On Render, and in Docker Compose for local debugging, the API stays reachable under its own address as well. This is not a gap, because the API enforces the access control itself ([REQ_8](REQ_8_Trainer_Access_Control.md)).

*Trainer cookie*

* The trainer sets the cookie for the common address. Since every request goes to the same site, it can be set with `HttpOnly`, `Secure` and `SameSite=Strict`. On `http://localhost`, `Secure` can be left out.

Acceptance Criteria:

* With `docker compose up`, the complete quiz flow, the session list, the dashboard and the upload work under `http://localhost:4200`, and the browser sends requests to no other address.
* The same works with `npm start` and an API running locally.
* The same UI image works locally and on Render, only its environment variables differ.
* Opening or reloading a view by its address, for example `/dashboard/isaqb-pool`, shows the view.
* An unknown address below `/api/` returns 404 and not the website.
* A cookie set for the common address arrives at the API.
* A schema violation in an uploaded file is shown with its location and rule, as without nginx.
* A file larger than 5 MB leads to a message that it is too large.
* If the API is not reachable, nginx answers with an error status, and the UI shows its error page. As soon as the API is back, it works again without restarting nginx.

## Consequences for Render

* The UI is deployed as a Docker web service instead of a static site. This departs from the recommendation in the [API review](../review-api-render-2026-08-16.md), which was made before a cookie was needed.
* On the free tier a web service goes to sleep when it is idle, a static site does not. The first visit may then have to wait for the UI and the API to start one after the other. For demonstrations this is acceptable; opening the page shortly before avoids it.
* The UI then also counts towards the 750 free instance hours, which all services share. That is unproblematic as long as an instance only runs for demonstrations.

## Open points

* How long nginx waits for the API. The API can take a while to start after sleeping, and if nginx gives up earlier, the first visit ends on the error page. The limit has to be chosen after measuring a start on Render.
* Whether the forwarding works on Render as described has not been tried yet.
