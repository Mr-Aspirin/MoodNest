import logging

from app.chains.builders.mood_analysis_chain import MoodAnalysisChainBuilder
from app.chains.context.mood_context import MoodAnalysisInput
from app.chains.interfaces.analysis import MoodAnalyzer
from app.chains.mood_analysis import MoodAnalysisChain
from app.core.config import Settings
from app.core.langchain_config import LangChainConfig
from app.schemas.entry import AnalysisPayload
from app.services.llm_facade import LlmFacade

logger = logging.getLogger(__name__)


class MoodAnalysisService:
    def __init__(self, settings: Settings, analyzer: MoodAnalyzer | None = None, config: LangChainConfig | None = None):
        self.settings = settings
        self.config = config or LangChainConfig()
        self.llm_facade = LlmFacade(settings)
        self.analysis_chain = analyzer or MoodAnalysisChain(
            builder=MoodAnalysisChainBuilder(self.llm_facade.deepseek_chat_factory, self.config)
        )

    async def analyze(self, payload: MoodAnalysisInput) -> AnalysisPayload:
        if not self.settings.deepseek_api_key:
            return self._fallback_analysis(payload)

        try:
            return await self.analysis_chain.ainvoke(payload)
        except Exception as exc:  # pragma: no cover - remote provider fallback
            logger.warning("LangChain mood analysis failed, fallback used: %s", exc)
            return self._fallback_analysis(payload)

    @staticmethod
    def _fallback_analysis(payload: MoodAnalysisInput) -> AnalysisPayload:
        emotion = payload.emotion_tags[0] if payload.emotion_tags else (
            "低落" if payload.mood_score <= 4 else "平静" if payload.mood_score <= 7 else "开心"
        )
        intensity = "高" if payload.mood_score <= 3 or payload.mood_score >= 9 else "中"
        probable_causes = ["近期压力累积", "需要一些休息和表达空间"]
        suggestions = ["做 3 次缓慢深呼吸", "把最在意的一件事写成一句话", "今晚尽量保证充足休息"]
        summary = f"你现在更偏向{emotion}，情绪强度{intensity}，这段感受值得被认真对待。"
        comfort_message = (
            "谢谢你把这些写下来。无论今天发生了什么，你已经在认真照顾自己的感受。"
            "先不用急着把一切都处理好，我们可以一步一步来。"
        )
        if "开心" in emotion or payload.mood_score >= 8:
            probable_causes = ["有让你感到满足或被支持的事情发生", "你对今天的一部分经历有积极体验"]
            suggestions = ["记下今天最想感谢的一件事", "把这份好状态延续到明天的小行动写下来", "在睡前回顾一次今天做得不错的地方"]
            comfort_message = "看到你记录下这份亮色很珍贵。把好心情留住，也是在给未来的自己积攒能量。"
            summary = f"你现在整体偏向{emotion}，状态不错，也适合顺手记录让你感到轻松或满足的原因。"
        return AnalysisPayload(
            primary_emotion=emotion,
            intensity=intensity,
            probable_causes=probable_causes,
            comfort_message=comfort_message,
            suggestions=suggestions,
            summary=summary,
        )
