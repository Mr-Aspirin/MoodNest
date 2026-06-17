from datetime import datetime

from pydantic import BaseModel, Field, field_validator


class AnalysisPayload(BaseModel):
    primary_emotion: str
    intensity: str
    probable_causes: list[str]
    comfort_message: str
    suggestions: list[str]
    summary: str


class MoodEntryCreate(BaseModel):
    content: str = Field(min_length=1, max_length=3000)
    mood_score: int = Field(ge=1, le=10)
    emotion_tags: list[str] = Field(min_length=1, max_length=5)

    @field_validator("emotion_tags")
    @classmethod
    def normalize_tags(cls, value: list[str]) -> list[str]:
        normalized = [tag.strip() for tag in value if tag.strip()]
        if not normalized:
            raise ValueError("请至少选择一个情绪标签。")
        return normalized


class MoodEntryResponse(BaseModel):
    id: int
    content: str
    mood_score: int
    emotion_tags: list[str]
    created_at: datetime
    analysis: AnalysisPayload

    model_config = {"from_attributes": True}


class MoodEntryListResponse(BaseModel):
    items: list[MoodEntryResponse]


class TrendPoint(BaseModel):
    date: str
    average_mood_score: float


class EmotionDistributionItem(BaseModel):
    emotion: str
    count: int


class TrendSummary(BaseModel):
    date_range_days: int
    average_mood_score: float
    mood_change: float
    dominant_emotion: str
    score_series: list[TrendPoint]
    emotion_distribution: list[EmotionDistributionItem]
