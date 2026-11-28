.PHONY: demo up down logs test test-ai test-ingest test-backend test-frontend smoke clean
COMPOSE = docker compose -f docker/docker-compose.yml

demo:            ## start the full stack with sample data + demo logins on http://localhost:8088
	$(COMPOSE) --env-file docker/.env.demo up --build -d
up:              ## production-style start (needs docker/.env)
	$(COMPOSE) --env-file docker/.env up --build -d
down:
	$(COMPOSE) --env-file docker/.env.demo down
logs:
	$(COMPOSE) --env-file docker/.env.demo logs -f --tail=100
test: test-ai test-ingest test-backend test-frontend
test-ai:
	cd ai-service && python3 -m unittest discover -s tests -t .
test-ingest:
	cd ingestion && python3 -m unittest discover -s tests
test-backend:
	cd backend && mvn -B verify
test-frontend:
	cd frontend && npm install && npm test && npm run build
smoke:           ## against a running demo stack
	scripts/smoke_test.sh http://localhost:8088
clean:
	$(COMPOSE) --env-file docker/.env.demo down -v
