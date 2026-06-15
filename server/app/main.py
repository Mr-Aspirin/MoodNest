from contextlib import asynccontextmanager

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from sqlalchemy import text

from app.api.routes.auth import router as auth_router
from app.api.routes.entries import router as entries_router
from app.api.routes.health import router as health_router
from app.api.routes.meta import router as meta_router
from app.api.routes.reminders import router as reminders_router
from app.core.config import get_settings
from app.core.database import Base, SessionLocal, engine
from app.core.logging import configure_logging
from app.core.schema_sync import sync_schema
from app.models import EmotionAnalysis, MoodEntry, ReminderSetting, User


@asynccontextmanager
async def lifespan(_: FastAPI):
    sync_schema(engine)
    Base.metadata.create_all(bind=engine)
    db = SessionLocal()
    try:
        db.execute(text("SELECT 1"))
        db.commit()
    finally:
        db.close()
    yield


settings = get_settings()
configure_logging()
app = FastAPI(title=settings.app_name, lifespan=lifespan)
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

app.include_router(health_router)
app.include_router(auth_router, prefix="/api")
app.include_router(meta_router, prefix="/api")
app.include_router(entries_router, prefix="/api")
app.include_router(reminders_router, prefix="/api")


@app.get("/")
def root() -> dict[str, str]:
    return {"message": "MoodNest API is running"}
