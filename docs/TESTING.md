# Testing

```bash
make test-ai         # 16 tests: parser, full chat pipeline on a synthetic dataset with a known +1.2 °C signal, i18n catalogue consistency, recommendations
make test-ingest     # 6 tests: Argovis profile → CSV, fixtures, request building, multipart
make test-backend    # mvn verify: unit + Spring integration tests (H2)
make test-frontend   # vitest (pure logic) + type-check + production build
make smoke           # end-to-end against a running demo stack (scripts/smoke_test.sh)
```

## Backend test classes
- `CsvRowParserTest`, `InsightGeneratorTest`, `LoginRateLimiterTest` — pure logic.
- `AuthFlowIntegrationTest` — 401 vs 403, garbage token, role gating, password policy, no self-promotion to ADMIN, rate limiting (MockMvc).
- `DataLayerIntegrationTest` — every analytics query and filter, float search/detail, CSV import (validation, idempotency, auto-region, delete), PDF generation and owner/admin access control.
- `FloatChatApplicationTests` — context smoke test.

## CI (`.github/workflows/ci.yml`)
Backend → AI → ingestion → frontend in parallel; then `e2e-smoke` boots the real compose stack with the demo env and runs
`scripts/smoke_test.sh` (health, 401/403, dashboard, explorer, chat, PDF + access control, CSV import → auto-region → delete).

## Known gaps
No browser-level (Playwright) tests; no load tests; Hindi/Tamil strings need native-speaker review; Argovis connector and LLM mode untested against live services.
