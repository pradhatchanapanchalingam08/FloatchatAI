"""FastAPI dependency: a request-scoped DataSource bound to a DB session."""
from fastapi import Depends
from sqlalchemy.orm import Session

from app.core.database import get_db
from app.data.source import SqlDataSource


def get_data_source(db: Session = Depends(get_db)) -> SqlDataSource:
    return SqlDataSource(db)
