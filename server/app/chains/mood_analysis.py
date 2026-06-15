import logging

from app.chains.builders.mood_analysis_chain import MoodAnalysisChainBuilder
from app.chains.context.mood_context import MoodAnalysisInput
from app.chains.interfaces.analysis import MoodAnalyzer
from app.schemas.entry import AnalysisPayload

logger = logging.getLogger(__name__)


class MoodAnalysisChain(MoodAnalyzer):
    def __init__(self, builder: MoodAnalysisChainBuilder):
        self._builder = builder
        self._chain = builder.build()

    async def ainvoke(self, payload: MoodAnalysisInput) -> AnalysisPayload:
        chain_input = self._builder.to_chain_input(
            content=payload.content,
            mood_score=payload.mood_score,
            emotion_tags=payload.emotion_tags,
            history_context=payload.history_context,
            history_summary=payload.history_summary,
        )
        return await self._chain.ainvoke(chain_input)
