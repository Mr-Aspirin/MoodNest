import json

from langchain_core.prompts import ChatPromptTemplate
from langchain_core.runnables import Runnable

from app.core.langchain_config import LangChainConfig
from app.llm.deepseek import DeepSeekChatFactory
from app.prompts.history_summary import HUMAN_PROMPT_TEMPLATE, SYSTEM_PROMPT
from app.schemas.chain import HistorySummaryPayload


class HistorySummaryChainBuilder:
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
            temperature=self.config.summary_temperature
        ).with_structured_output(HistorySummaryPayload)
        return prompt | structured_model

    @staticmethod
    def to_chain_input(entries: list[dict[str, str | int | list[str]]]) -> dict[str, str]:
        return {"history_records": json.dumps(entries, ensure_ascii=False)}
