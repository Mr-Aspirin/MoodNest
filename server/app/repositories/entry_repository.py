from datetime import date, datetime, time, timedelta

from sqlalchemy import Select, func, select
from sqlalchemy.orm import Session, joinedload

from app.models.entry import MoodEntry
from app.models.user import User


class MoodEntryRepository:
    def __init__(self, db: Session):
        self.db = db

    def add(self, entry: MoodEntry) -> MoodEntry:
        self.db.add(entry)
        self.db.commit()
        self.db.refresh(entry)
        return entry

    def list_recent(self, user: User, limit: int = 30, target_date: date | None = None) -> list[MoodEntry]:
        stmt = select(MoodEntry).options(joinedload(MoodEntry.analysis)).where(MoodEntry.user_id == user.id)
        if target_date is not None:
            start = datetime.combine(target_date, time.min)
            end = datetime.combine(target_date, time.max)
            stmt = stmt.where(MoodEntry.created_at >= start, MoodEntry.created_at <= end)
        stmt = stmt.order_by(MoodEntry.created_at.desc()).limit(limit)
        return list(self.db.scalars(stmt).unique())

    def get_recent_context(self, user: User, limit: int = 7) -> list[MoodEntry]:
        stmt = (
            select(MoodEntry)
            .options(joinedload(MoodEntry.analysis))
            .where(MoodEntry.user_id == user.id)
            .order_by(MoodEntry.created_at.desc())
            .limit(limit)
        )
        return list(self.db.scalars(stmt).unique())

    def get_trend_window(self, user: User, days: int) -> list[MoodEntry]:
        start = datetime.now() - timedelta(days=days - 1)
        stmt = (
            select(MoodEntry)
            .options(joinedload(MoodEntry.analysis))
            .where(MoodEntry.user_id == user.id)
            .where(MoodEntry.created_at >= start)
            .order_by(MoodEntry.created_at.asc())
        )
        return list(self.db.scalars(stmt).unique())

    def get_by_id(self, user: User, entry_id: int) -> MoodEntry | None:
        stmt: Select[tuple[MoodEntry]] = (
            select(MoodEntry)
            .options(joinedload(MoodEntry.analysis))
            .where(MoodEntry.id == entry_id, MoodEntry.user_id == user.id)
        )
        return self.db.scalar(stmt)

    def delete(self, entry: MoodEntry) -> None:
        self.db.delete(entry)
        self.db.commit()
