from datetime import datetime

from pydantic import BaseModel, Field


class ReminderRequest(BaseModel):
    hour: int = Field(ge=0, le=23)
    minute: int = Field(ge=0, le=59)
    enabled: bool = True
    label: str = Field(default="记录今天的心情", min_length=1, max_length=100)


class ReminderResponse(BaseModel):
    id: int
    hour: int
    minute: int
    enabled: bool
    label: str
    updated_at: datetime

    model_config = {"from_attributes": True}
