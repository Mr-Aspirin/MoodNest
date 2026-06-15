from app.models.entry import MoodEntry
from app.schemas.entry import AnalysisPayload, MoodEntryListResponse, MoodEntryResponse


def serialize_entry(entry: MoodEntry) -> MoodEntryResponse:
    return MoodEntryResponse.model_validate(
        {
            "id": entry.id,
            "content": entry.content,
            "mood_score": entry.mood_score,
            "emotion_tags": entry.emotion_tags,
            "created_at": entry.created_at,
            "analysis": {
                "primary_emotion": entry.analysis.primary_emotion,
                "intensity": entry.analysis.intensity,
                "probable_causes": entry.analysis.probable_causes,
                "comfort_message": entry.analysis.comfort_message,
                "suggestions": entry.analysis.suggestions,
                "summary": entry.analysis.summary,
            },
        }
    )


def serialize_entries(entries: list[MoodEntry]) -> MoodEntryListResponse:
    return MoodEntryListResponse(
        items=[serialize_entry(entry) for entry in entries if entry.analysis is not None]
    )
