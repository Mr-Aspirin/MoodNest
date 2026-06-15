from sqlalchemy import select
from sqlalchemy.orm import Session

from app.models.reminder import ReminderSetting
from app.models.user import User


class ReminderRepository:
    def __init__(self, db: Session):
        self.db = db

    def get(self, user: User) -> ReminderSetting | None:
        stmt = select(ReminderSetting).where(ReminderSetting.user_id == user.id).order_by(ReminderSetting.id.asc()).limit(1)
        return self.db.scalar(stmt)

    def save(self, reminder: ReminderSetting) -> ReminderSetting:
        self.db.add(reminder)
        self.db.commit()
        self.db.refresh(reminder)
        return reminder
