from datetime import datetime
import unittest

from app.chains.summaries.history_summary import HistorySummarizer
from app.models.analysis import EmotionAnalysis
from app.models.entry import MoodEntry


class FakeSummaryGenerator:
    async def summarize(self, entries: list[MoodEntry]) -> str:
        return f"fake-summary:{len(entries)}"


def build_entry(entry_id: int, emotion: str, score: int) -> MoodEntry:
    entry = MoodEntry(
        id=entry_id,
        content=f"entry-{entry_id}",
        mood_score=score,
        emotion_tags=[emotion],
        created_at=datetime(2026, 6, 15, 8, 0, 0),
    )
    entry.analysis = EmotionAnalysis(
        entry_id=entry_id,
        primary_emotion=emotion,
        intensity="中",
        probable_causes=["work"],
        comfort_message="msg",
        suggestions=["rest"],
        summary=f"{emotion}-summary",
    )
    return entry


class HistorySummarizerTests(unittest.IsolatedAsyncioTestCase):
    async def test_uses_generator_for_older_entries(self) -> None:
        summarizer = HistorySummarizer(
            detail_limit=2,
            summary_limit=5,
            summary_generator=FakeSummaryGenerator(),
        )
        entries = [
            build_entry(1, "焦虑", 3),
            build_entry(2, "疲惫", 4),
            build_entry(3, "平静", 6),
            build_entry(4, "开心", 8),
        ]

        detail_context, summary = await summarizer.summarize(entries)

        self.assertEqual(len(detail_context), 2)
        self.assertEqual(summary, "fake-summary:2")

    async def test_fallback_summary_when_no_generator(self) -> None:
        summarizer = HistorySummarizer(detail_limit=1, summary_limit=4)
        entries = [
            build_entry(1, "焦虑", 4),
            build_entry(2, "平静", 6),
            build_entry(3, "开心", 8),
        ]

        detail_context, summary = await summarizer.summarize(entries)

        self.assertEqual(len(detail_context), 1)
        self.assertIn("更早的 2 条记录平均分约", summary)


if __name__ == "__main__":
    unittest.main()
