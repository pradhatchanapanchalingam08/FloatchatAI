# Deployment guide

## 1. Configure
`cp docker/.env.example docker/.env` and set at minimum `POSTGRES_PASSWORD`, `JWT_SECRET` (`openssl rand -base64 48`),
`ADMIN_EMAIL`, `ADMIN_PASSWORD`. The stack will not start without the first two. The bootstrap admin is created
only when no admin exists, so changing these later does not reset anything.

## 2. Run
```bash
make up                       # builds images, starts postgres → backend (migrations) → ai-service → frontend
curl -f http://localhost/api/actuator/health
```
Startup order is enforced by healthchecks: the backend runs Flyway before the AI service starts.

## 3. TLS
Terminate HTTPS in front of the `frontend` container (Caddy, Traefik, nginx, a cloud load balancer). Forward
`X-Forwarded-For` / `X-Forwarded-Proto` (the backend honours them for client IPs). Set `CORS_ORIGINS` to your public origin if
anything calls the API cross-origin (the bundled SPA is same-origin and does not need it).

## 4. Data
Log in as admin → **Admin → Datasets**, or use the CLI (see `DATA.md`). Use `--dry-run`-style review: produce a CSV first, inspect it, then upload.

## 5. Operations checklist
- **Backups:** `docker compose exec postgres pg_dump -U floatchat_user floatchat > backup.sql` on a schedule; also back up the `reports` volume (or accept regenerating PDFs).
- **Upgrades:** `git pull && make up` — Flyway applies new migrations automatically. Never edit an applied migration; add `V3__…sql`.
- **Logs:** `docker compose logs -f backend ai-service`. The audit trail is in Admin → Audit log.
- **Scaling:** frontend/AI/backend are stateless except the in-memory login limiter and the `reports` volume; for >1 backend replica move both to shared infrastructure.
- **Secrets:** never commit `docker/.env`. Rotating `JWT_SECRET` logs everyone out.
- **Do not** expose PostgreSQL publicly (it binds to 127.0.0.1 by default) or the AI service (internal network only).
- **LLM mode:** set `USE_LLM=true` and `OPENAI_API_KEY` (or `OPENAI_BASE_URL` for a local server). Only already-computed numbers are sent; failures fall back to templates.
