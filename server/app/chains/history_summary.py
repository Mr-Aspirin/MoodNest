from app.chains.builders.history_summary_chain import HistorySummaryChainBuilder
from app.chains.interfaces.summary import HistorySummaryGenerator
from app.models.entry import MoodEntry
from app.schemas.chain import HistorySummaryPayload


class HistorySummaryChain(HistorySummaryGenerator):
    def __init__(self, builder: HistorySummaryChainBuilder):
        self._builder = builder
        self._chain = builder.build()

    async def summarize(self, entries: list[MoodEntry]) -> str:
        chain_input = self._builder.to_chain_input(
            [
                {
                    "content": entry.content,
                    "mood_score": entry.mood_score,
                    "emotion_tags": entry.emotion_tags,
                    "analysis_summary": entry.analysis.summary if entry.analysis else "",
                    "primary_emotion": entry.analysis.primary_emotion if entry.analysis else "",
                }
                for entry in entries
            ]
        )
        result: HistorySummaryPayload = await self._chain.ainvoke(chain_input)
        return result.summary
