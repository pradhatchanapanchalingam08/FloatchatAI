# Architecture

## Components and responsibilities

| Component | Owns | Never does |
|---|---|---|
| **React SPA** | UI state, charts (Chart.js), maps (Leaflet), URL-synced filters | Talks only to `/api` (Spring Boot) |
| **Spring Boot** | Auth/RBAC, **all writes**, schema (Flyway), explorer aggregates, PDF reports, dataset import, audit | Contains no NLU; delegates chat to the AI service |
| **AI service (FastAPI)** | Intent parsing, region/year/depth/float entity extraction, stats, forecast, anomaly, recommendations, i18n | Writes to the database; is exposed publicly |
| **PostgreSQL** | Single source of truth | — |
| **ingestion CLI** | Converting external ARGO data to the import CSV | Touches the database directly |

Request path for chat: `SPA → POST /api/chat/query → (JWT + rate/validation) → ChatService → AI service → DataSource → PostgreSQL`;
the backend logs the query (`query_logs`) and returns the AI payload unchanged.

## Data model
`ocean_regions` ─< `argo_floats` ─< `argo_profiles` ─< `measurements`; `datasets` tags imported profiles (so a bad import is removable);
`users`, `query_logs`, `saved_dashboards`, `reports`, `audit_logs`. Schema lives in `backend/src/main/resources/db/migration`.
Sample data is an *opt-in* migration (`db/sample`, enabled with `FLYWAY_EXTRA_LOCATIONS=,classpath:db/sample`).

## "Real ARGO later, no frontend changes" — how it is actually achieved
1. **Write path:** real data enters through one validated import (`POST /api/admin/datasets/upload`, CSV format in `docs/DATA.md`) — used by the admin UI and by `ingestion/`.
2. **Read path (AI):** the pipeline depends on the `DataSource` protocol (`ai-service/app/data/source.py`). `SqlDataSource` reads PostgreSQL; a live-API implementation would be a drop-in replacement. Tests use `InMemoryDataSource`.
3. **Read path (UI):** the frontend only knows the REST contract; it cannot tell sample from real data.

## Security model
- Stateless JWT (HS256, 8 h). Invalid/expired token ⇒ clean 401 JSON; role violations ⇒ 403 JSON; both enforced at URL level and with `@PreAuthorize`.
- Deactivating a user blocks them on the next request (the filter re-checks `enabled`), not at token expiry.
- BCrypt; password policy (8+ chars, letter + digit); self-registration can never produce an ADMIN; last-active-admin cannot be demoted/deactivated; failed logins rate-limited per client+email; every sensitive action audited.
- Reports: stored server-side, file path never sent to clients, download limited to owner/admin.
- CSV import: size-capped (25 MB), per-row validation of physical ranges, idempotent by (float, cycle).
- AI service is on the internal Docker network only; nginx does not proxy to it. Internal errors are logged, never returned.
- The production profile refuses to start with the development JWT secret.

## Extension points
| Concern | Today | Upgrade path |
|---|---|---|
| NLU | Rule-based parser, multilingual keywords | LangChain agent / intent classifier behind `parse_query` |
| Answer phrasing | Templates (`i18n.py`); optional LLM rewording via `USE_LLM` | Local models via `OPENAI_BASE_URL` (Ollama/vLLM) |
| Forecast | Linear trend | SARIMA/Prophet behind `forecast()` |
| Anomalies | Z-score on monthly means | Seasonal decomposition / Isolation Forest |
| Rate limiting | In-memory | Redis / reverse proxy |
| Large archives | SQL aggregation + pandas on filtered rows | Materialised views / TimescaleDB continuous aggregates |
