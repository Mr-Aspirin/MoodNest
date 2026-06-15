from fastapi import Depends
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from sqlalchemy.orm import Session

from app.core.config import Settings, get_settings
from app.core.database import get_db
from app.core.langchain_config import LangChainConfig, build_langchain_config
from app.chains.builders.history_summary_chain import HistorySummaryChainBuilder
from app.repositories.entry_repository import MoodEntryRepository
from app.repositories.reminder_repository import ReminderRepository
from app.chains.context.mood_context import MoodContextBuilder
from app.chains.history_summary import HistorySummaryChain
from app.chains.summaries.history_summary import HistorySummarizer
from app.models.user import User
from app.repositories.user_repository import UserRepository
from app.services.auth_service import AuthService
from app.services.entry_service import MoodEntryService
from app.services.llm_facade import LlmFacade
from app.services.mood_analysis_service import MoodAnalysisService
from app.services.reminder_service import ReminderService


bearer_scheme = HTTPBearer(auto_error=True)


def get_settings_dep() -> Settings:
    return get_settings()


def get_db_dep(db: Session = Depends(get_db)) -> Session:
    return db


def get_langchain_config(settings: Settings = Depends(get_settings_dep)) -> LangChainConfig:
    return build_langchain_config(settings)


def get_history_summarizer(
    config: LangChainConfig = Depends(get_langchain_config),
) -> HistorySummarizer:
    return HistorySummarizer(
        detail_limit=config.recent_detail_limit,
        summary_limit=config.history_summary_limit,
    )


def get_mood_context_builder(
    settings: Settings = Depends(get_settings_dep),
    config: LangChainConfig = Depends(get_langchain_config),
    summarizer: HistorySummarizer = Depends(get_history_summarizer),
) -> MoodContextBuilder:
    llm_facade = LlmFacade(settings)
    summary_chain = HistorySummaryChain(
        HistorySummaryChainBuilder(llm_facade.deepseek_chat_factory, config)
    )
    return MoodContextBuilder(
        HistorySummarizer(
            detail_limit=summarizer.detail_limit,
            summary_limit=summarizer.summary_limit,
            summary_generator=summary_chain,
        )
    )


def get_mood_analysis_service(
    settings: Settings = Depends(get_settings_dep),
    config: LangChainConfig = Depends(get_langchain_config),
) -> MoodAnalysisService:
    return MoodAnalysisService(settings, config=config)


def get_mood_entry_service(
    db: Session = Depends(get_db_dep),
    mood_analysis_service: MoodAnalysisService = Depends(get_mood_analysis_service),
    context_builder: MoodContextBuilder = Depends(get_mood_context_builder),
    config: LangChainConfig = Depends(get_langchain_config),
) -> MoodEntryService:
    repository = MoodEntryRepository(db)
    return MoodEntryService(repository, mood_analysis_service, context_builder, config)


def get_reminder_service(db: Session = Depends(get_db_dep)) -> ReminderService:
    repository = ReminderRepository(db)
    return ReminderService(repository)


def get_auth_service(
    db: Session = Depends(get_db_dep),
    settings: Settings = Depends(get_settings_dep),
) -> AuthService:
    repository = UserRepository(db)
    return AuthService(settings, repository)


def get_current_user(
    credentials: HTTPAuthorizationCredentials = Depends(bearer_scheme),
    service: AuthService = Depends(get_auth_service),
) -> User:
    return service.get_current_user(credentials.credentials)
