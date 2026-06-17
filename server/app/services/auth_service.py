from datetime import UTC, datetime, timedelta

import jwt
from fastapi import HTTPException, status
from passlib.context import CryptContext

from app.core.config import Settings
from app.models.user import User
from app.repositories.user_repository import UserRepository
from app.schemas.auth import (
    AuthTokenResponse,
    UserLoginRequest,
    UserProfileResponse,
    UserProfileUpdateRequest,
    UserRegisterRequest,
)


class AuthService:
    def __init__(self, settings: Settings, user_repository: UserRepository):
        self.settings = settings
        self.user_repository = user_repository
        self.password_context = CryptContext(schemes=["bcrypt"], deprecated="auto")

    def register(self, payload: UserRegisterRequest) -> AuthTokenResponse:
        existing = self.user_repository.get_by_email(payload.email)
        if existing is not None:
            raise HTTPException(status_code=status.HTTP_409_CONFLICT, detail="该邮箱已注册。")

        user_count = self.user_repository.count_users()
        user = self.user_repository.create(
            email=payload.email,
            display_name=payload.display_name,
            password_hash=self.password_context.hash(payload.password),
        )
        if user_count == 0:
            self.user_repository.assign_orphaned_data_to_user(user.id)
        return self._build_auth_response(user)

    def login(self, payload: UserLoginRequest) -> AuthTokenResponse:
        user = self.user_repository.get_by_email(payload.email)
        if user is None or not self.password_context.verify(payload.password, user.password_hash):
            raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="邮箱或密码错误。")
        if not user.is_active:
            raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail="当前账户不可用。")
        return self._build_auth_response(user)

    def get_current_user(self, token: str) -> User:
        try:
            payload = jwt.decode(
                token,
                self.settings.jwt_secret_key,
                algorithms=[self.settings.jwt_algorithm],
            )
        except jwt.PyJWTError as exc:
            raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="登录状态无效，请重新登录。") from exc

        user_id = payload.get("sub")
        if not user_id:
            raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="登录状态无效，请重新登录。")
        try:
            user_id_int = int(user_id)
        except (TypeError, ValueError) as exc:
            raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="登录状态无效，请重新登录。") from exc

        user = self.user_repository.get_by_id(user_id_int)
        if user is None or not user.is_active:
            raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="当前用户不存在或已失效。")
        return user

    def update_profile(self, user: User, payload: UserProfileUpdateRequest) -> UserProfileResponse:
        password_hash: str | None = None
        if payload.current_password and payload.new_password:
            if not self.password_context.verify(payload.current_password, user.password_hash):
                raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail="当前密码不正确。")
            password_hash = self.password_context.hash(payload.new_password)

        updated = self.user_repository.update_profile(
            user=user,
            display_name=payload.display_name,
            password_hash=password_hash,
        )
        return UserProfileResponse.model_validate(updated)

    def _build_auth_response(self, user: User) -> AuthTokenResponse:
        expires_at = datetime.now(UTC) + timedelta(minutes=self.settings.jwt_access_token_expire_minutes)
        token = jwt.encode(
            {
                "sub": str(user.id),
                "email": user.email,
                "exp": expires_at,
            },
            self.settings.jwt_secret_key,
            algorithm=self.settings.jwt_algorithm,
        )
        return AuthTokenResponse(
            access_token=token,
            user=UserProfileResponse.model_validate(user),
        )
