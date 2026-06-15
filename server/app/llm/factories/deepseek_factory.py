from app.core.config import Settings
from app.llm.deepseek import DeepSeekChatFactory


def build_deepseek_factory(settings: Settings) -> DeepSeekChatFactory:
    return DeepSeekChatFactory(settings)
