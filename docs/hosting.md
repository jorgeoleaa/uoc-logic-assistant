# Hosting the API: options for Jorge to choose

The frontend goes to **Cloudflare Pages** (free; the plan's choice). This page is only about the
API container (`ghcr.io/<owner>/<repo>/logic-api`, built by the release workflow).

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

**Claude's recommendation:** Render if you want the least setup (its deploy hook plugs straight
into `release.yml`) and accept the slow first request on the free plan; Cloud Run if you want
fast cold starts and a free tier that will not run out with a demo's traffic.

## What to set after choosing

| Where | Name | Value |
| --- | --- | --- |
| Repository secret | `API_DEPLOY_HOOK_URL` | The host's deploy hook (or replace the step with the host's CLI) |
| Repository variable | `API_URL` | The public URL of the API, written into the frontend's `config.js` |
| Repository secrets | `CLOUDFLARE_API_TOKEN`, `CLOUDFLARE_ACCOUNT_ID` | For Cloudflare Pages |
| Repository variable | `CLOUDFLARE_PAGES_PROJECT` | The Pages project name |
| Host environment | `LOGIC_CORS_ALLOWEDORIGINS` | The frontend's origin only, e.g. `https://logic.jorgeolea.pages.dev` |
