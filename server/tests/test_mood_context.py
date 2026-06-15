from datetime import datetime
import unittest

from app.chains.context.mood_context import MoodContextBuilder
from app.models.analysis import EmotionAnalysis
from app.models.entry import MoodEntry
from app.schemas.entry import MoodEntryCreate


class FakeSummarizer:
    async def summarize(self, entries: list[MoodEntry]):
        return (
            [{"content": item.content, "mood_score": item.mood_score, "emotion_tags": item.emotion_tags} for item in entries[:1]],
            f"summary:{len(entries)}",
        )


def build_entry(entry_id: int) -> MoodEntry:
    entry = MoodEntry(
        id=entry_id,
        content=f"entry-{entry_id}",
        mood_score=6,
        emotion_tags=["平静"],
        created_at=datetime(2026, 6, 15, 8, 0, 0),
    )
    entry.analysis = EmotionAnalysis(
        entry_id=entry_id,
        primary_emotion="平静",
        intensity="中",
        probable_causes=["routine"],
        comfort_message="msg",
        suggestions=["rest"],
        summary="summary",
    )
    return entry


class MoodContextBuilderTests(unittest.IsolatedAsyncioTestCase):
    async def test_builds_context_with_summary(self) -> None:
        builder = MoodContextBuilder(FakeSummarizer())
        payload = MoodEntryCreate(content="today", mood_score=7, emotion_tags=["平静"])

        context = await builder.build(payload, [build_entry(1), build_entry(2)])

        self.assertEqual(context.content, "today")
        self.assertEqual(context.mood_score, 7)
        self.assertEqual(context.history_summary, "summary:2")
        self.assertEqual(len(context.history_context), 1)


if __name__ == "__main__":
    unittest.main()
