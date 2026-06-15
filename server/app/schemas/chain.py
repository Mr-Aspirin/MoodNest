from pydantic import BaseModel, Field


class HistorySummaryPayload(BaseModel):
    summary: str = Field(min_length=1, max_length=500)
