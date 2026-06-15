from fastapi import APIRouter, Depends

from app.api.deps import get_langchain_config, get_settings_dep
from app.core.config import Settings
from app.core.langchain_config import LangChainConfig

router = APIRouter(prefix="/meta", tags=["meta"])


@router.get("/info")
def app_info(settings: Settings = Depends(get_settings_dep)) -> dict[str, object]:
    return {
        "app_name": settings.app_name,
        "environment": settings.app_env,
        "llm_provider": "deepseek",
        "llm_model": settings.deepseek_model,
        "langchain_enabled": True,
        "thinking_enabled": settings.deepseek_enable_thinking,
        "auth_enabled": True,
    }


@router.get("/chain")
def chain_info(settings: Settings = Depends(get_settings_dep)) -> dict[str, object]:
    return {
        "analysis_chain": "mood_analysis",
        "provider": "deepseek",
        "model": settings.deepseek_model,
        "structured_output": "AnalysisPayload",
        "context_builder": "MoodContextBuilder",
        "prompt_template": "ChatPromptTemplate",
    }


@router.get("/langchain-config")
def langchain_config_info(
    config: LangChainConfig = Depends(get_langchain_config),
) -> dict[str, object]:
    return {
        "analysis_temperature": config.analysis_temperature,
        "summary_temperature": config.summary_temperature,
        "history_summary_limit": config.history_summary_limit,
        "recent_entries_limit": config.recent_entries_limit,
        "recent_detail_limit": config.recent_detail_limit,
    }
