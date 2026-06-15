import logging

from app.chains.history_summary import HistorySummaryChain
from app.chains.interfaces.summary import HistorySummaryGenerator
from app.models.entry import MoodEntry
from app.schemas.chain import HistorySummaryPayload

logger = logging.getLogger(__name__)

class HistorySummarizer:
    def __init__(
        self,
        *,
        detail_limit: int,
        summary_limit: int,
        summary_generator: HistorySummaryGenerator | None = None,
    ):
        self.detail_limit = detail_limit
        self.summary_limit = summary_limit
        self.summary_generator = summary_generator

    async def summarize(self, entries: list[MoodEntry]) -> tuple[list[dict[str, str | int | list[str]]], str]:
        if not entries:
            return [], "暂无历史记录。"

        detailed_entries = entries[: self.detail_limit]
        older_entries = entries[self.detail_limit : self.summary_limit]

        detail_context = [
            {
                "content": item.content,
                "mood_score": item.mood_score,
                "emotion_tags": item.emotion_tags,
                "analysis_summary": item.analysis.summary if item.analysis else "",
                "primary_emotion": item.analysis.primary_emotion if item.analysis else "",
            }
            for item in detailed_entries
        ]

        if not older_entries:
            return detail_context, "近期历史较短，无需额外摘要。"

        if self.summary_generator is None:
            return detail_context, self._fallback_summary(older_entries)

        try:
            summary = await self.summary_generator.summarize(older_entries)
            return detail_context, summary
        except Exception as exc:  # pragma: no cover - remote provider fallback
            logger.warning("History summary chain failed, fallback used: %s", exc)
            return detail_context, self._fallback_summary(older_entries)

    @staticmethod
    def _fallback_summary(older_entries: list[MoodEntry]) -> str:
        if not older_entries:
            return "近期历史较短，无需额外摘要。"

        emotions = [item.analysis.primary_emotion for item in older_entries if item.analysis]
        average_score = round(sum(item.mood_score for item in older_entries) / len(older_entries), 2)
        dominant_text = "、".join(sorted(set(emotions))[:2]) if emotions else "暂无明显主情绪"
        return f"更早的 {len(older_entries)} 条记录平均分约 {average_score}，高频情绪偏向 {dominant_text}。"
