"""FloatChat AI service entrypoint:  uvicorn app.main:app --port 8000"""
import logging

from fastapi import FastAPI, Request
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import JSONResponse
from sqlalchemy import text

from app.api import analytics_router, chat_router
from app.core.config import settings
from app.core.database import engine

logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(name)s %(message)s")
log = logging.getLogger("floatchat.ai")

app = FastAPI(title=settings.APP_NAME, version="1.1.0",
              description="NLU / insight microservice for FloatChat (SIH25040). Called by the Spring Boot backend.")

app.add_middleware(CORSMiddleware, allow_origins=settings.CORS_ORIGINS, allow_credentials=True,
                   allow_methods=["GET", "POST"], allow_headers=["*"])

app.include_router(chat_router.router, prefix=settings.API_PREFIX)
app.include_router(analytics_router.router, prefix=settings.API_PREFIX)


@app.exception_handler(Exception)
async def unhandled(request: Request, exc: Exception):
    log.exception("Unhandled error on %s", request.url.path)       # details stay in the logs
    return JSONResponse(status_code=500, content={"detail": "Internal error while processing the request."})


@app.get("/health")
def health():
    """Liveness + database reachability, used by Docker healthchecks."""
    try:
        with engine.connect() as conn:
            conn.execute(text("SELECT 1"))
        return {"status": "ok", "database": "up"}
    except Exception:       # noqa: BLE001
        return JSONResponse(status_code=503, content={"status": "degraded", "database": "down"})
