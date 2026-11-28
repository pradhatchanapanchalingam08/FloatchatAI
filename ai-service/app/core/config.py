"""
Central configuration for the FloatChat AI microservice.

All values are overridable via environment variables (see docker/docker-compose.yml).
Keeping this in one Pydantic Settings object means every other module imports
`settings` instead of reading os.environ directly, which makes the service
straightforward to test and to re-point at a different database or LLM.
"""
from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    # --- Service ---
    APP_NAME: str = "FloatChat AI Service"
    API_PREFIX: str = "/api/v1"
    ENV: str = "development"

    # --- Database (same PostgreSQL instance the Spring Boot backend uses) ---
    DATABASE_URL: str = "postgresql+psycopg2://floatchat_user:floatchat_pass@localhost:5432/floatchat"

    # --- LLM configuration ---
    # If OPENAI_API_KEY is unset, the service automatically falls back to a
    # deterministic, rule-based natural-language generator (see
    # services/llm_adapter.py). This lets the whole system run fully offline
    # for the SIH demo while still being architected for a real LLM swap-in.
    OPENAI_API_KEY: str | None = None
    OPENAI_MODEL: str = "gpt-4o-mini"
    USE_LLM: bool = False

    # --- CORS ---
    OPENAI_BASE_URL: str | None = None
    CORS_ORIGINS: list[str] = ["http://localhost:5173", "http://localhost:3000", "http://localhost:8080"]

    model_config = SettingsConfigDict(env_file=".env", extra="ignore")


settings = Settings()
