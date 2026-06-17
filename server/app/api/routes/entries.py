from datetime import date

from fastapi import APIRouter, Depends, Response, status

from app.api.deps import get_current_user, get_mood_entry_service
from app.api.serializers import serialize_entries, serialize_entry
from app.models.user import User
from app.schemas.entry import MoodEntryCreate, MoodEntryListResponse, MoodEntryResponse, TrendSummary
from app.services.entry_service import MoodEntryService

router = APIRouter(prefix="/entries", tags=["entries"])


@router.post("", response_model=MoodEntryResponse)
async def create_entry(
    payload: MoodEntryCreate,
    user: User = Depends(get_current_user),
    service: MoodEntryService = Depends(get_mood_entry_service),
) -> MoodEntryResponse:
    entry = await service.create_entry(user, payload)
    return serialize_entry(entry)


@router.get("", response_model=MoodEntryListResponse)
def list_entries(
    date: date | None = None,
    limit: int = 30,
    user: User = Depends(get_current_user),
    service: MoodEntryService = Depends(get_mood_entry_service),
) -> MoodEntryListResponse:
    entries = service.list_entries(user=user, target_date=date, limit=min(max(limit, 1), 100))
    return serialize_entries(entries)


@router.get("/trends", response_model=TrendSummary)
def get_trends(
    days: int = 7,
    user: User = Depends(get_current_user),
    service: MoodEntryService = Depends(get_mood_entry_service),
) -> TrendSummary:
    days = min(max(days, 3), 30)
    return service.build_trend_summary(user, days)


@router.delete("/{entry_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_entry(
    entry_id: int,
    user: User = Depends(get_current_user),
    service: MoodEntryService = Depends(get_mood_entry_service),
) -> Response:
    service.delete_entry(user, entry_id)
    return Response(status_code=status.HTTP_204_NO_CONTENT)
