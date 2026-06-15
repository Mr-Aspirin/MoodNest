from dataclasses import dataclass

from app.core.config import Settings


@dataclass(slots=True)
class LangChainConfig:
    analysis_temperature: float = 0.7
    summary_temperature: float = 0.3
    history_summary_limit: int = 6
    recent_entries_limit: int = 12
    recent_detail_limit: int = 4


def build_langchain_config(_: Settings) -> LangChainConfig:
    return LangChainConfig()
