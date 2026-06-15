from dataclasses import dataclass

from app.models.entry import MoodEntry
from app.schemas.entry import MoodEntryCreate
from app.chains.summaries.history_summary import HistorySummarizer


@dataclass(slots=True)
class MoodAnalysisInput:
    content: str
    mood_score: int
    emotion_tags: list[str]
    history_context: list[dict[str, str | int | list[str]]]
    history_summary: str


class MoodContextBuilder:
    def __init__(self, summarizer: HistorySummarizer):
        self.summarizer = summarizer

    async def build(self, payload: MoodEntryCreate, recent_entries: list[MoodEntry]) -> MoodAnalysisInput:
        history_context, history_summary = await self.summarizer.summarize(recent_entries)
        return MoodAnalysisInput(
            content=payload.content,
            mood_score=payload.mood_score,
            emotion_tags=payload.emotion_tags,
            history_context=history_context,
            history_summary=history_summary,
        )
