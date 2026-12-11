# 🌊 FloatChat — AI-powered conversational access to ARGO ocean data

SIH25040. Ask questions in English, हिन्दी or தமிழ் — *"Show sea temperature near Chennai"*,
*"Compare Bay of Bengal temperatures between 2023 and 2025"* — and get an answer, a chart, a map and a
plain-language insight. Explore the float network with filters, heat maps, depth profiles and T-S diagrams,
generate PDF reports, and manage users and datasets as an administrator.

```
 Browser ─► nginx (React SPA) ─► Spring Boot API ─► PostgreSQL   (Flyway migrations, all writes)
                                      └──────────► Python AI service ─► PostgreSQL (read-only)
 ingestion/  (CLI) ── Argovis / CSV ──► Spring Boot  /admin/datasets/upload   (the single write path for new data)
```

## Quick start (demo, ~3 minutes)

Requires Docker + Docker Compose.

```bash
make demo            # = docker compose --env-file docker/.env.demo up --build -d
open http://localhost:8088
```
 **ADMIN MAIL ID:floatchat2025ai@gmail.com
 PASSWORD:float@2025**
Demo logins (password `Password@123`): `admin@floatchat.in` · `researcher@floatchat.in` · `student@floatchat.in`.
The demo loads a bundled **synthetic** sample dataset (24 floats, 2023–2025, with a built-in warming trend).
Run `make smoke` for an automated end-to-end check of the running stack.

## Production-style deployment

```bash
cp docker/.env.example docker/.env      # set POSTGRES_PASSWORD, JWT_SECRET (openssl rand -base64 48), ADMIN_EMAIL/PASSWORD
make up
```
No demo accounts, no sample data, no default secrets (the backend refuses to start with the development JWT secret
in the `prod` profile). Put TLS in front (see [docs/DEPLOYMENT.md](docs/DEPLOYMENT.md)), then log in as the bootstrap
admin and load real data via **Admin → Datasets** or the `ingestion/` tool ([docs/DATA.md](docs/DATA.md)).

## Features

| Area | What you get |
|---|---|
| **Auth & roles** | Register/login (JWT, BCrypt), roles Admin / Researcher / Student, login rate-limiting, deactivation takes effect immediately, admins provisioned only by admins |
| **AI chat** | Intents: temperature / salinity / pressure lookup, year-vs-year comparison, **depth profile**, float listing, **forecast**, **anomaly detection**; understands regions, years ("2024", "last year"), depth ("at 500m", "surface"), float IDs; Hindi/Tamil questions *and* fully localised answers; voice input; data-driven suggestions; history; unrecognised questions get guidance rather than a wrong answer |
| **Explorer** | Filters: region, ocean, float ID, date range, depth range (URL-synced, shareable). Time series (dual axis), depth profile, T-S diagram, depth×month heat map, float map, AI insights, **CSV and PNG export**, **saved dashboards** |
| **Map** | Leaflet GIS, status-coloured markers, search/filter, click for latest profile table + float history |
| **Dashboard** | KPIs, 12-month trend anchored to the data's own date range, floats per region, recent queries |
| **Reports** | One-click PDF: selection, statistics, AI insights, trend + depth charts, location plot, float table; owner/admin-only download |
| **Admin** | Users (create, role, activate/deactivate, last-admin protection), **dataset import** (validated CSV, idempotent, delete), usage analytics, audit log |
| **Platform** | Dark/light theme, mobile layout, Flyway migrations, OpenAPI docs (`/api/swagger-ui.html`), health probes, structured errors, CI |

## Repository layout

```
frontend/    React 19 + Vite + TypeScript + Tailwind (+ vitest)      backend/    Spring Boot 3 / Java 21 / Maven
ai-service/  FastAPI NLU + insights (stdlib unittest)                ingestion/  Argovis/CSV → import CSV (stdlib only)
docker/      compose + env templates                                 scripts/    end-to-end smoke test
docs/        ARCHITECTURE · DEPLOYMENT · DATA · TESTING               .github/    CI (build, test, e2e smoke)
```

## Verification status — read this

Built and checked in a network-less sandbox: **no Maven, npm, Docker or PostgreSQL were available**, so the full
stack has *not* been booted by me. What was and wasn't actually executed:

| Executed here (passing) | Not executed here — CI / first run will exercise it |
|---|---|
| 16 AI-pipeline tests (all 4 brief queries, filters, languages, forecast, anomaly, help fallback) | `mvn verify` (Spring context, 3 test classes incl. DB-backed integration tests) |
| 6 ingestion tests; connector CSV accepted by the Java importer's validator | `npm install && npm run build`, vitest |
| Java: `CsvRowParser`, `InsightGenerator`, `LoginRateLimiter` compiled + run (13 assertions) | Flyway migrations on real PostgreSQL; Hibernate query execution |
| Frontend pure logic (heat-map pivot, colour scale, CSV, URL filters) run with Node | Docker images, compose, `scripts/smoke_test.sh` |
| All Java files parse; whole frontend type-checks (strict) against stubbed third-party types | Live Argovis API; LLM mode (`USE_LLM=true`); browsers; Hindi/Tamil native-speaker review |

Expect a small number of first-run fixes (a version pin, a type nit). The CI pipeline is set up to surface them
in order: unit tests → integration tests → build → containerised end-to-end smoke test. See [docs/TESTING.md](docs/TESTING.md).

## Honest limitations

- The bundled dataset is **synthetic**, generated by `database/generate_seed.py`; it is not real ARGO data.
- NLU is rule-based by design (deterministic, explainable, free, offline). `USE_LLM=true` only *rephrases* computed results.
- Forecasts are a linear trend through monthly means — a trend indicator, not a weather model.
- Login rate-limiting is in-memory (single backend instance); use the proxy or Redis if you scale out.
- Aggregations run in SQL, but the AI service loads filtered rows into pandas: fine for regional queries, but for the full global ARGO archive add pre-aggregation.
