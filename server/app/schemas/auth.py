from datetime import datetime

from pydantic import BaseModel, EmailStr, Field, model_validator


class UserRegisterRequest(BaseModel):
    email: EmailStr
    password: str = Field(min_length=6, max_length=128)
    display_name: str = Field(min_length=1, max_length=100)


class UserLoginRequest(BaseModel):
    email: EmailStr
    password: str = Field(min_length=6, max_length=128)


class UserProfileUpdateRequest(BaseModel):
    display_name: str = Field(min_length=1, max_length=100)
    current_password: str | None = Field(default=None, min_length=6, max_length=128)
    new_password: str | None = Field(default=None, min_length=6, max_length=128)

    @model_validator(mode="after")
    def validate_password_change(self) -> "UserProfileUpdateRequest":
        if bool(self.current_password) != bool(self.new_password):
            raise ValueError("如需修改密码，请同时填写当前密码和新密码。")
        if self.current_password and self.new_password and self.current_password == self.new_password:
            raise ValueError("新密码不能与当前密码相同。")
        return self


class UserProfileResponse(BaseModel):
    id: int
    email: EmailStr
    display_name: str
    created_at: datetime

    model_config = {"from_attributes": True}


class AuthTokenResponse(BaseModel):
    access_token: str
    token_type: str = "bearer"
    user: UserProfileResponse
