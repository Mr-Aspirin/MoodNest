from typing import Protocol

from app.chains.context.mood_context import MoodAnalysisInput
from app.schemas.entry import AnalysisPayload


class MoodAnalyzer(Protocol):
    async def ainvoke(self, payload: MoodAnalysisInput) -> AnalysisPayload:
        ...
