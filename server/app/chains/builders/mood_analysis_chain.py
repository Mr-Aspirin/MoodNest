import json

from langchain_core.prompts import ChatPromptTemplate
from langchain_core.runnables import Runnable

from app.core.langchain_config import LangChainConfig
from app.llm.deepseek import DeepSeekChatFactory
from app.prompts.mood_analysis import HUMAN_PROMPT_TEMPLATE, SYSTEM_PROMPT
from app.schemas.entry import AnalysisPayload


class MoodAnalysisChainBuilder:
    def __init__(self, chat_factory: DeepSeekChatFactory, config: LangChainConfig):
        self.chat_factory = chat_factory
        self.config = config

    def build(self) -> Runnable:
        prompt = ChatPromptTemplate.from_messages(
            [
                ("system", SYSTEM_PROMPT),
                ("human", HUMAN_PROMPT_TEMPLATE),
            ]
        )
        structured_model = self.chat_factory.build(
            temperature=self.config.analysis_temperature
        ).with_structured_output(AnalysisPayload)
        return prompt | structured_model

    @staticmethod
    def to_chain_input(
        *,
        content: str,
        mood_score: int,
        emotion_tags: list[str],
        history_context: list[dict[str, str | int | list[str]]],
        history_summary: str,
    ) -> dict[str, str]:
        return {
            "current_entry": json.dumps(
                {
                    "content": content,
                    "mood_score": mood_score,
                    "emotion_tags": emotion_tags,
                    "history_context": history_context,
                },
                ensure_ascii=False,
            ),
            "history_summary": history_summary,
        }
