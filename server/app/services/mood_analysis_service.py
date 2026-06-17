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
        emotion = payload.emotion_tags[0] if payload.emotion_tags else MoodAnalysisService._infer_emotion_from_score(
            payload.mood_score
        )
        intensity = MoodAnalysisService._infer_intensity_from_score(payload.mood_score)
        probable_causes = ["近期压力累积", "有些感受还没完全说出来"]
        suggestions = ["先慢慢呼吸 3 次", "写下一件最在意的小事", "今晚尽量早点休息"]
        summary = f"你现在更偏向{emotion}，情绪强度{intensity}，值得先照顾好自己的感受。"
        comfort_message = (
            "谢谢你把这些写下来。先不用急着把一切都想清楚，"
            "把此刻的感受看见，本身就是很重要的一步。"
        )

        if payload.mood_score <= 2:
            probable_causes = ["压力或委屈累积得比较明显", "你现在可能很需要喘口气"]
            suggestions = ["先离开让你紧绷的事情 5 分钟", "联系一个你信任的人", "把今晚最想减轻的一件负担写下来"]
            comfort_message = "看得出来你现在真的很难受。先别要求自己马上振作，先把自己安顿好更重要。"
            summary = f"你现在更偏向{emotion}，而且这份感受已经比较强了，先照顾自己会比立刻解决问题更重要。"
        elif payload.mood_score <= 4:
            probable_causes = ["最近有些事情在消耗你的精力", "心里可能压着一件反复想到的事"]
            suggestions = ["先做一件最小的整理", "把担心的事写成一句话", "给自己留一点安静时间"]
        elif payload.mood_score <= 6:
            probable_causes = ["今天整体还算平稳，但心里可能有在意的点", "有些情绪还没有完全散开"]
            suggestions = ["记下今天最在意的一件事", "留意一下让你放松的时刻", "今晚做一件简单的小事照顾自己"]
            summary = f"你现在整体偏向{emotion}，情绪起伏不算大，但仍然有值得认真留意的感受。"
        elif payload.mood_score <= 8:
            probable_causes = ["今天有一些让你安心或满足的片段", "你的状态整体在往舒服的方向走"]
            suggestions = ["记下今天让你舒服的一刻", "把这份状态延续到明天", "睡前回顾一次今天做得不错的地方"]
            comfort_message = "看到你状态还不错很珍贵。把这些让你舒服的片段记下来，也是在帮自己积攒能量。"
            summary = f"你现在整体偏向{emotion}，状态不错，也适合顺手记下让你感觉变好的原因。"
        else:
            probable_causes = ["今天出现了让你很满足或被支持的事情", "你的能量感现在比较充足"]
            suggestions = ["记下今天最想感谢的一件事", "把这份好状态分享给未来的自己", "想一件明天也能延续的小事"]
            comfort_message = "这份明亮的状态很珍贵。把它记下来，不只是记录好心情，也是给未来的自己留下一点光。"
            summary = f"你现在整体偏向{emotion}，而且状态很亮，这份好感受很值得被认真记住。"

        return AnalysisPayload(
            primary_emotion=emotion,
            intensity=intensity,
            probable_causes=probable_causes,
            comfort_message=comfort_message,
            suggestions=suggestions,
            summary=summary,
        )

    @staticmethod
    def _infer_emotion_from_score(score: int) -> str:
        if score <= 2:
            return "难受"
        if score <= 4:
            return "低落"
        if score <= 6:
            return "平静"
        if score <= 8:
            return "轻松"
        return "开心"

    @staticmethod
    def _infer_intensity_from_score(score: int) -> str:
        if score <= 2 or score >= 9:
            return "高"
        if score <= 4 or score >= 7:
            return "中"
        return "低"
