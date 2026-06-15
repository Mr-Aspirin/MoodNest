from app.core.config import Settings
from app.llm.factories.deepseek_factory import build_deepseek_factory
from app.llm.deepseek import DeepSeekChatFactory


class LlmFacade:
    def __init__(self, settings: Settings):
        self.settings = settings
        self.deepseek_chat_factory: DeepSeekChatFactory = build_deepseek_factory(settings)

    def build_chat_model(self):
        return self.deepseek_chat_factory.build()
