from fastapi import APIRouter, Depends

from app.api.deps import get_current_user, get_reminder_service
from app.models.user import User
from app.schemas.reminder import ReminderRequest, ReminderResponse
from app.services.reminder_service import ReminderService

router = APIRouter(prefix="/reminders", tags=["reminders"])


@router.get("", response_model=ReminderResponse)
def get_reminder(
    user: User = Depends(get_current_user),
    service: ReminderService = Depends(get_reminder_service),
) -> ReminderResponse:
    reminder = service.get_or_create_default(user)
    return ReminderResponse.model_validate(reminder)


@router.put("", response_model=ReminderResponse)
def update_reminder(
    payload: ReminderRequest,
    user: User = Depends(get_current_user),
    service: ReminderService = Depends(get_reminder_service),
) -> ReminderResponse:
    reminder = service.update(user, payload)
    return ReminderResponse.model_validate(reminder)
