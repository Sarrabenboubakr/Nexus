import logging
import os
import time
from contextlib import asynccontextmanager

from fastapi import FastAPI, HTTPException, Request
from sqlalchemy import text

import py_eureka_client.eureka_client as eureka_client  # EUREKA

import app.models  # noqa: F401 - register SQLAlchemy models before create_all
from app.clients.project_client import current_auth_header
from app.controllers.alert_controller import router as alert_router
from app.controllers.budget_controller import router as budget_router
from app.controllers.expense_controller import router as expense_router
from app.database.connection import Base, engine

logger = logging.getLogger(__name__)

# EUREKA : configuration (modifiable par variables d'environnement)
EUREKA_SERVER = os.getenv(
    "EUREKA_SERVER",
    "http://host.docker.internal:8761/eureka/,http://host.docker.internal:8762/eureka/",
)
SERVICE_NAME = os.getenv("SERVICE_NAME", "budget-service")
SERVICE_PORT = int(os.getenv("SERVICE_PORT", "8089"))
EUREKA_INSTANCE_HOST = os.getenv("EUREKA_INSTANCE_HOST", "localhost")


def _init_database_tables(max_attempts: int = 10, delay_seconds: float = 2.0) -> None:
    """Create missing tables on startup, retrying briefly while DB boots."""
    for attempt in range(1, max_attempts + 1):
        try:
            Base.metadata.create_all(bind=engine)
            return
        except Exception as exc:
            if attempt == max_attempts:
                logger.error("Failed to initialize database tables: %s", exc)
                raise
            logger.warning(
                "Database not ready (attempt %d/%d), retrying in %.1fs...",
                attempt,
                max_attempts,
                delay_seconds,
            )
            time.sleep(delay_seconds)


@asynccontextmanager
async def lifespan(app: FastAPI):
    if os.getenv("AUTO_CREATE_TABLES", "true").lower() == "true":
        _init_database_tables()

    # EUREKA : enregistrement au démarrage
    eureka_registered = False
    try:
        await eureka_client.init_async(
            eureka_server=EUREKA_SERVER,
            app_name=SERVICE_NAME,
            instance_port=SERVICE_PORT,
            instance_host=EUREKA_INSTANCE_HOST,
            instance_id=f"{SERVICE_NAME}:{SERVICE_PORT}",
        )
        eureka_registered = True
        logger.info("Registered in Eureka as %s", SERVICE_NAME)
    except Exception as exc:
        # Le service continue de fonctionner même si Eureka est indisponible
        logger.error("Eureka registration failed: %s", exc)

    yield

    # EUREKA : désenregistrement à l'arrêt
    if eureka_registered:
        try:
            await eureka_client.stop_async()
        except Exception as exc:
            logger.warning("Eureka shutdown error: %s", exc)


app = FastAPI(
    title="Budget Microservice",
    description="API for managing budgets, expenses and alerts",
    version="1.0.0",
    lifespan=lifespan,
)

app.include_router(budget_router)
app.include_router(expense_router)
app.include_router(alert_router)


@app.middleware("http")
async def propagate_authorization_header(request: Request, call_next):
    token = current_auth_header.set(request.headers.get("Authorization"))
    try:
        return await call_next(request)
    finally:
        current_auth_header.reset(token)


@app.get("/")
def home():
    return {
        "message": "Budget Microservice is running"
    }


@app.get("/health")
def health():
    try:
        with engine.connect() as connection:
            connection.execute(text("SELECT 1"))
        return {"status": "UP"}
    except Exception as exc:
        raise HTTPException(status_code=503, detail=f"Database unavailable: {exc}") from exc


# EUREKA /