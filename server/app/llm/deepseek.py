from langchain_deepseek import ChatDeepSeek

from app.core.config import Settings


class DeepSeekChatFactory:
    def __init__(self, settings: Settings):
        self.settings = settings

    def build(self, *, temperature: float = 0.7) -> ChatDeepSeek:
        extra_body: dict[str, object] = {}
        if not self.settings.deepseek_enable_thinking:
            # DeepSeek supports thinking control, but through provider-specific
            # request extensions rather than top-level OpenAI-compatible fields.
            extra_body["thinking"] = {"type": "disabled"}

        return ChatDeepSeek(
            model=self.settings.deepseek_model,
            api_key=self.settings.deepseek_api_key,
            base_url=self.settings.deepseek_base_url,
            temperature=temperature,
            timeout=45,
            extra_body=extra_body or None,
        )
