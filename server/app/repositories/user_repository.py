from sqlalchemy import func, select
from sqlalchemy.orm import Session

from app.models.entry import MoodEntry
from app.models.reminder import ReminderSetting
from app.models.user import User


class UserRepository:
    def __init__(self, db: Session):
        self.db = db

    def get_by_email(self, email: str) -> User | None:
        stmt = select(User).where(func.lower(User.email) == email.lower())
        return self.db.scalar(stmt)

    def get_by_id(self, user_id: int) -> User | None:
        return self.db.get(User, user_id)

    def count_users(self) -> int:
        stmt = select(func.count(User.id))
        return int(self.db.scalar(stmt) or 0)

    def create(self, email: str, display_name: str, password_hash: str) -> User:
        user = User(
            email=email.lower(),
            display_name=display_name.strip(),
            password_hash=password_hash,
            is_active=True,
        )
        self.db.add(user)
        self.db.commit()
        self.db.refresh(user)
        return user

    def update_profile(self, user: User, display_name: str, password_hash: str | None = None) -> User:
        user.display_name = display_name.strip()
        if password_hash is not None:
            user.password_hash = password_hash
        self.db.add(user)
        self.db.commit()
        self.db.refresh(user)
        return user

    def assign_orphaned_data_to_user(self, user_id: int) -> None:
        self.db.query(MoodEntry).filter(MoodEntry.user_id.is_(None)).update(
            {MoodEntry.user_id: user_id},
            synchronize_session=False,
        )
        self.db.query(ReminderSetting).filter(ReminderSetting.user_id.is_(None)).update(
            {ReminderSetting.user_id: user_id},
            synchronize_session=False,
        )
        self.db.commit()
