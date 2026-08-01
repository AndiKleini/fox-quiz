# KIND deployment

Runs the whole quizzler system on a single-node [KIND](https://kind.sigs.k8s.io/)
cluster behind an **nginx ingress**, split into capability bundles:

| Capability | Namespace | Pods (replicas) |
|------------|-----------|-----------------|
| quizzler   | `quizzler`  | `quizzler-ui` (2), `quizzler-api` (2), `quizzler-db` (1, PostgreSQL) |

Every pod runs **two replicas except the database pod**, which is a single
instance bound to a `ReadWriteOnce` PVC.

## Prerequisites

- `docker`, `kind`, `kubectl` on the PATH.
- Host ports **80** and **443** free (the cluster maps them into the node).
- `*.localhost` resolving to `127.0.0.1`. Browsers do this automatically; for
  `curl`/CLI add to `/etc/hosts`:
  ```
  127.0.0.1  quizzler.localhost api.quizzler.localhost
  ```

## Deploy

```bash
cd kind-deployment
./deploy.sh
```

The script:
1. creates the `quizzler` KIND cluster (`kind-cluster.yaml`) if absent,
2. builds the images under a unique per-run tag `<git-sha>-<timestamp>`
   (UIs with `--build-arg NG_CONFIGURATION=kind` so the ingress host URLs are
   baked in),
3. `kind load`s the images into the node,
4. installs the vendored `ingress-nginx.yaml` (kind provider, controller v1.11.3),
5. rewrites the manifests' `:kind` image placeholder to the run's tag and
   `kubectl apply`s all capability bundles — applying only the difference,
6. waits for every rollout.

Because the image tag changes each run, `apply` sees a real diff in the
Deployment's image field and rolls the pods automatically — no `rollout restart`
is needed. Re-run `./deploy.sh` after a code change, or `./deploy.sh --no-build`
to reuse the most recently built tag (reload + re-apply only).

## Rolling updates (cluster stays up)

Once the cluster is running, roll a new version of the **app services** (UIs and
APIs) without recreating the cluster or touching the database or the ingress:

```bash
cd kind-deployment
./rolling-update.sh                       # build + roll all app services
./rolling-update.sh quizzler-api          # roll only the named service(s)
./rolling-update.sh quizzler-api quizzler-ui
./rolling-update.sh --no-build quizzler-api   # reuse newest built tag, just roll
```

Valid service names: `quizzler-api` `quizzler-ui`.

The script builds + `kind load`s the selected images under a fresh per-run tag
and triggers the rollout with `kubectl set image` (so only the app Deployments
change). It **refuses to run if the cluster is absent** — unlike `deploy.sh`, it
never creates infrastructure; the cluster is meant to stay available across
rollouts.

Availability is guaranteed by the Deployments' rolling-update strategy
(`maxUnavailable: 0`, `maxSurge: 1`): a new pod must pass its readiness probe
before an old one is removed, so each service keeps serving throughout. The
database and ingress are never restarted. Use `deploy.sh` instead when you also
need to (re)apply infrastructure or config/manifest changes beyond the image.

## Access

| URL | Routes to |
|-----|-----------|
| http://quizzler.localhost | `quizzler-ui` |
| http://api.quizzler.localhost | `quizzler-api` |

## Connecting to the databases

The PostgreSQL instance is exposed on the host as a `NodePort` service mapped
in through the cluster (so no `port-forward` process is needed):

| Database | Engine | Host | Port | DB / user / password |
|----------|--------|------|------|----------------------|
| quizzler-db | PostgreSQL | localhost | 5432 | quizzler / quizzler / quizzler |

Point DBeaver / pgAdmin / `psql` at e.g. `postgresql://quizzler:quizzler@localhost:5432/quizzler`.

> The host-port mapping (30432→5432) lives in `kind-cluster.yaml`
> and is applied at cluster creation. If the cluster already exists you must
> recreate it (`kind delete cluster --name quizzler` then `./deploy.sh`) for the
> new port to take effect. Ensure host port 5432 is free (stop the
> docker-compose stack or a local Postgres first). In-cluster apps are
> unaffected — they keep reaching the DB via the ClusterIP service DNS.

For a one-off connection without exposing ports you can instead use:

```bash
kubectl -n quizzler  port-forward svc/quizzler-db  5432:5432
```

## Routing model

`ingress-nginx` listens on node port 80 (mapped to host 80) and routes by host:

```
quizzler.localhost       -> quizzler-ui:80
api.quizzler.localhost   -> quizzler-api:8080
```

Browser-facing URLs are the ingress hosts above.

CORS on the API is set to its UI's ingress host via `CORS_ALLOWED_ORIGINS`.

## Seeding

`quizzler-api`'s existing `SeedDataInitializer` seeds `quizzler-db` on first
startup; it is idempotent (no-op once data exists). With two `quizzler-api`
replicas starting together there is a brief seed race — the pod that loses the
unique-id insert restarts once, then sees the data already present and starts
cleanly. The seed therefore converges without manual steps.

## Teardown

```bash
kind delete cluster --name quizzler
```

## Relationship to docker-compose

The same Dockerfiles back both setups. `docker-compose` builds the default
(`production`/localhost) UI configuration and exposes everything on localhost;
KIND builds the `kind` UI configuration and routes through the ingress. The
backend images are identical — CORS and cross-service URLs are environment-driven.
