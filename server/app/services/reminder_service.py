from app.models.reminder import ReminderSetting
from app.models.user import User
from app.repositories.reminder_repository import ReminderRepository
from app.schemas.reminder import ReminderRequest


class ReminderService:
    def __init__(self, repository: ReminderRepository):
        self.repository = repository

    def get_or_create_default(self, user: User) -> ReminderSetting:
        reminder = self.repository.get(user)
        if reminder is not None:
            return reminder
        reminder = ReminderSetting(user_id=user.id, hour=21, minute=0, enabled=True, label="记录今天的心情")
        return self.repository.save(reminder)

    def update(self, user: User, payload: ReminderRequest) -> ReminderSetting:
        reminder = self.repository.get(user)
        if reminder is None:
            reminder = ReminderSetting(
                user_id=user.id,
                hour=payload.hour,
                minute=payload.minute,
                enabled=payload.enabled,
                label=payload.label,
            )
        else:
            reminder.hour = payload.hour
            reminder.minute = payload.minute
            reminder.enabled = payload.enabled
            reminder.label = payload.label
        return self.repository.save(reminder)
