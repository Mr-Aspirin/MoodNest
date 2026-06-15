from typing import Protocol

from app.models.entry import MoodEntry


class HistorySummaryGenerator(Protocol):
    async def summarize(self, entries: list[MoodEntry]) -> str:
        ...
