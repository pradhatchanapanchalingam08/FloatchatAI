"""
SQLAlchemy engine/session for the AI microservice.

The AI service reads from the SAME PostgreSQL database the Spring Boot
backend writes to (schema owned by backend/src/main/resources/db/migration). This service never
creates or migrates tables - it is read-mostly, aside from nothing it writes;
all writes (auth, floats, reports) stay in the Java backend, keeping a single
source of truth for persistence and a clean single-responsibility split.
"""
from sqlalchemy import create_engine
from sqlalchemy.orm import sessionmaker, Session
from contextlib import contextmanager

from app.core.config import settings

engine = create_engine(settings.DATABASE_URL, pool_pre_ping=True, pool_size=5, max_overflow=10)
SessionLocal = sessionmaker(autocommit=False, autoflush=False, bind=engine)


def get_db():
    """FastAPI dependency that yields a request-scoped DB session."""
    db = SessionLocal()
    try:
        yield db
    finally:
        db.close()


@contextmanager
def db_session() -> Session:
    """Context-manager variant for use outside of FastAPI request handlers."""
    db = SessionLocal()
    try:
        yield db
    finally:
        db.close()
