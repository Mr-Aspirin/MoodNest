from datetime import date, datetime
import unittest

from app.models.analysis import EmotionAnalysis
from app.models.entry import MoodEntry
from app.models.user import User
from app.repositories.entry_repository import MoodEntryRepository


class FakeScalarResult:
    def __init__(self, items):
        self.items = items

    def unique(self):
        return self.items


class FakeSession:
    def __init__(self, items):
        self.items = items
        self.last_stmt = None

    def scalars(self, stmt):
        self.last_stmt = stmt
        return FakeScalarResult(self.items)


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


class MoodEntryRepositoryTests(unittest.TestCase):
    def test_list_recent_with_date_filter_returns_items(self) -> None:
        session = FakeSession([build_entry(1), build_entry(2)])
        repository = MoodEntryRepository(session)
        user = User(
            id=1,
            email="tester@example.com",
            display_name="Tester",
            password_hash="hash",
            is_active=True,
        )

        items = repository.list_recent(user=user, limit=5, target_date=date(2026, 6, 15))

        self.assertEqual(len(items), 2)
        self.assertIsNotNone(session.last_stmt)


if __name__ == "__main__":
    unittest.main()
