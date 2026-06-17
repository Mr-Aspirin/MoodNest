from datetime import date
from statistics import mean

from fastapi import HTTPException, status

from app.chains.context.mood_context import MoodContextBuilder
from app.core.langchain_config import LangChainConfig
from app.models.analysis import EmotionAnalysis
from app.models.entry import MoodEntry
from app.models.user import User
from app.repositories.entry_repository import MoodEntryRepository
from app.schemas.entry import (
    EmotionDistributionItem,
    MoodEntryCreate,
    TrendPoint,
    TrendSummary,
)
from app.services.mood_analysis_service import MoodAnalysisService


class MoodEntryService:
    def __init__(
        self,
        repository: MoodEntryRepository,
        mood_analysis_service: MoodAnalysisService,
        context_builder: MoodContextBuilder,
        config: LangChainConfig,
    ):
        self.repository = repository
        self.mood_analysis_service = mood_analysis_service
        self.context_builder = context_builder
        self.config = config

    async def create_entry(self, user: User, payload: MoodEntryCreate) -> MoodEntry:
        recent_entries = self.repository.get_recent_context(user=user, limit=self.config.recent_entries_limit)
        context = await self.context_builder.build(payload, recent_entries)
        analysis = await self.mood_analysis_service.analyze(context)
        entry = MoodEntry(
            user_id=user.id,
            content=payload.content,
            mood_score=payload.mood_score,
            emotion_tags=payload.emotion_tags,
            analysis=EmotionAnalysis(
                primary_emotion=analysis.primary_emotion,
                intensity=analysis.intensity,
                probable_causes=analysis.probable_causes,
                comfort_message=analysis.comfort_message,
                suggestions=analysis.suggestions,
                summary=analysis.summary,
            ),
        )
        return self.repository.add(entry)

    def list_entries(self, user: User, target_date: date | None = None, limit: int = 30) -> list[MoodEntry]:
        return self.repository.list_recent(user=user, limit=limit, target_date=target_date)

    def delete_entry(self, user: User, entry_id: int) -> None:
        entry = self.repository.get_by_id(user=user, entry_id=entry_id)
        if entry is None:
            raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="记录不存在或已删除。")
        self.repository.delete(entry)

    def build_trend_summary(self, user: User, days: int) -> TrendSummary:
        entries = self.repository.get_trend_window(user=user, days=days)
        if not entries:
            return TrendSummary(
                date_range_days=days,
                average_mood_score=0.0,
                mood_change=0.0,
                dominant_emotion="暂无数据",
                score_series=[],
                emotion_distribution=[],
            )

        grouped_scores: dict[str, list[int]] = {}
        emotion_counter: dict[str, int] = {}
        for entry in entries:
            day = entry.created_at.strftime("%Y-%m-%d")
            grouped_scores.setdefault(day, []).append(entry.mood_score)
            emotion = entry.analysis.primary_emotion if entry.analysis else "未分析"
            emotion_counter[emotion] = emotion_counter.get(emotion, 0) + 1

        score_series = [
            TrendPoint(
                date=day,
                average_mood_score=round(mean(scores), 2),
            )
            for day, scores in grouped_scores.items()
        ]
        distribution = [
            EmotionDistributionItem(emotion=emotion, count=count)
            for emotion, count in sorted(emotion_counter.items(), key=lambda item: item[1], reverse=True)
        ]
        first_score = score_series[0].average_mood_score
        last_score = score_series[-1].average_mood_score
        average_score = round(mean(entry.mood_score for entry in entries), 2)
        return TrendSummary(
            date_range_days=days,
            average_mood_score=average_score,
            mood_change=round(last_score - first_score, 2),
            dominant_emotion=distribution[0].emotion if distribution else "暂无数据",
            score_series=score_series,
            emotion_distribution=distribution,
        )
