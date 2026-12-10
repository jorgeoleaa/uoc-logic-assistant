# Hosting

How the app is hosted, and the options that were compared for the API container.

What the API needs: one small container, Java 21, about **512 MB of RAM** (the JVM with Spring Boot
uses 200–300 MB at rest), no database, no disk, and an HTTP health check
(`/actuator/health/readiness`). The traffic of a portfolio demo is low and bursty, so a host that
scales to zero is enough, at the price of a cold start of a few seconds.

> Prices are from Claude's knowledge (mid-2026) and change often: **check each provider's pricing
> page before deciding.**

| Host | How it would run | Approximate cost | Cold start | Deploy on release |
| --- | --- | --- | --- | --- |
| **Google Cloud Run** | Container from GHCR (via Artifact Registry remote repository), scales to zero | Free tier covers a demo (monthly free vCPU-seconds and 2 M requests); a card is required | 5–10 s for the JVM after idle | `gcloud run deploy` with a service-account key, or a deploy hook |
| **Fly.io** | One shared-cpu-1x machine, 512 MB, auto-stop when idle | Pay as you go; a small machine that sleeps most of the time costs a few dollars a month | 3–8 s after auto-stop | `flyctl deploy --image` with `FLY_API_TOKEN` |
| **Render** | Web service from the image | Free instance sleeps after 15 min idle (and has 512 MB); the paid starter instance is about 7 USD a month | 30–60 s on the free plan | Built-in deploy hook URL → `API_DEPLOY_HOOK_URL` |
| **Koyeb** | Web service from the image | Small free or low-cost instance, depending on the current plans | Some seconds after sleep | Deploy hook or CLI |
| **Oracle Cloud Always Free** | An ARM VM with Docker, run by hand | Free (generous ARM VM), but you manage the VM, TLS and updates | None (always on) | SSH step in the workflow |

**Decision (Jorge, 2026-12-10):** the API on **Render** (where the portfolio's backend already
is) and the frontend on **Cloudflare Pages**. Both redeploy on every push to `main`, so a fix
is online a few minutes after the push.

## Setting it up (once)

### 1. API on Render

1. Render → **New → Blueprint** → choose the `uoc-logic-assistant` repository. Render reads
   [`render.yaml`](../render.yaml): a free Docker web service `uoc-logic-api` in Frankfurt, built
   from the root `Dockerfile`, with the health check on `/actuator/health/readiness`.
2. It asks for `LOGIC_CORS_ALLOWEDORIGINS`. Put the Pages site and its previews, separated by a
   comma: `https://<project>.pages.dev,https://*.<project>.pages.dev` (you can fill it in after
   step 2 and redeploy).
3. When the first deploy ends, open `https://<service>.onrender.com/actuator/health`: it should
   say `{"status":"UP"}`. The Swagger UI is at `/swagger-ui.html`.

### 2. Frontend on Cloudflare Pages

1. Cloudflare → **Workers & Pages → Create → Pages → Connect to Git** → the same repository.
2. Build settings:

   | Setting | Value |
   | --- | --- |
   | Production branch | `main` |
   | Framework preset | None |
   | Root directory | _(empty: the repository root)_ |
   | Build command | `cd frontend && npm ci && npm run build:pages` |
   | Build output directory | `frontend/dist/frontend/browser` |

   The build command installs the dependencies itself, so it works whether or not Pages detects
   the `package.json` (it does not look inside `frontend/` when the root directory is empty).

3. Environment variables (production and preview):

   | Name | Value |
   | --- | --- |
   | `API_URL` | `https://<service>.onrender.com` (the Render URL, no trailing slash) |
   | `NODE_VERSION` | `22` |

4. The build writes `config.js` with `API_URL` (`scripts/write-config.mjs`); `public/_redirects`
   gives the Angular routes their fallback, and `public/_headers` keeps `config.js` out of the
   cache. `frontend/.npmrc` sets `legacy-peer-deps`, which npm 10 needs for this project.

### 3. Check

Open the Pages URL and solve an example. The first request after 15 minutes idle wakes the free
Render instance (30–60 s): the app sends a request to wake the API as soon as the page loads, so
the wait usually overlaps with typing.

## If it fails

| Symptom | Likely cause |
| --- | --- |
| "No se puede conectar con el servidor" | `API_URL` missing or wrong in Pages, or Render still waking up |
| The browser console shows a CORS error | `LOGIC_CORS_ALLOWEDORIGINS` does not include the Pages origin |
| Pages build fails in `npm ci` | `NODE_VERSION` is not 22 |
| `Could not read package.json` at `/opt/buildhome/repo` | The build command does not start with `cd frontend &&` |
| Render deploy fails | Look at the Docker build log in Render; the same image is built in CI |

## Other options considered

The table above. A paid Render instance (about 7 USD a month) removes the cold start, if the
demo needs it.
