import unittest

from fastapi import HTTPException
from pydantic import ValidationError

from app.schemas.auth import UserLoginRequest, UserProfileUpdateRequest, UserRegisterRequest
from app.services.auth_service import AuthService


class InMemoryUser:
    def __init__(self, user_id: int, email: str, display_name: str, password_hash: str, is_active: bool = True):
        self.id = user_id
        self.email = email
        self.display_name = display_name
        self.password_hash = password_hash
        self.is_active = is_active
        self.created_at = "2026-06-16T00:00:00"


class FakeUserRepository:
    def __init__(self) -> None:
        self.users: list[InMemoryUser] = []
        self.assigned_user_id: int | None = None

    def get_by_email(self, email: str) -> InMemoryUser | None:
        email = email.lower()
        return next((user for user in self.users if user.email.lower() == email), None)

    def get_by_id(self, user_id: int) -> InMemoryUser | None:
        return next((user for user in self.users if user.id == user_id), None)

    def count_users(self) -> int:
        return len(self.users)

    def create(self, email: str, display_name: str, password_hash: str) -> InMemoryUser:
        user = InMemoryUser(
            user_id=len(self.users) + 1,
            email=email,
            display_name=display_name,
            password_hash=password_hash,
        )
        self.users.append(user)
        return user

    def update_profile(self, user: InMemoryUser, display_name: str, password_hash: str | None = None) -> InMemoryUser:
        user.display_name = display_name
        if password_hash is not None:
            user.password_hash = password_hash
        return user

    def assign_orphaned_data_to_user(self, user_id: int) -> None:
        self.assigned_user_id = user_id


class FakeSettings:
    jwt_secret_key = "test-secret"
    jwt_algorithm = "HS256"
    jwt_access_token_expire_minutes = 60


class AuthServiceTests(unittest.TestCase):
    def setUp(self) -> None:
        self.repository = FakeUserRepository()
        self.service = AuthService(FakeSettings(), self.repository)

    def test_register_creates_user_and_returns_token(self) -> None:
        response = self.service.register(
            UserRegisterRequest(
                email="tester@example.com",
                password="secret123",
                display_name="Tester",
            )
        )

        self.assertEqual(response.user.email, "tester@example.com")
        self.assertEqual(len(self.repository.users), 1)
        self.assertEqual(self.repository.assigned_user_id, 1)
        self.assertTrue(response.access_token)

    def test_register_rejects_duplicate_email(self) -> None:
        self.service.register(
            UserRegisterRequest(
                email="tester@example.com",
                password="secret123",
                display_name="Tester",
            )
        )

        with self.assertRaises(HTTPException) as context:
            self.service.register(
                UserRegisterRequest(
                    email="tester@example.com",
                    password="secret123",
                    display_name="Tester Again",
                )
            )

        self.assertEqual(context.exception.status_code, 409)
        self.assertEqual(context.exception.detail, "该邮箱已注册。")

    def test_register_rejects_blank_display_name(self) -> None:
        with self.assertRaises(ValidationError) as context:
            UserRegisterRequest(
                email="tester@example.com",
                password="secret123",
                display_name="   ",
            )

        self.assertIn("请输入昵称。", str(context.exception))

    def test_register_rejects_blank_email(self) -> None:
        with self.assertRaises(ValidationError) as context:
            UserRegisterRequest(
                email="   ",
                password="secret123",
                display_name="Tester",
            )

        self.assertIn("请输入邮箱地址。", str(context.exception))

    def test_login_rejects_wrong_password(self) -> None:
        self.service.register(
            UserRegisterRequest(
                email="tester@example.com",
                password="secret123",
                display_name="Tester",
            )
        )

        with self.assertRaises(HTTPException) as context:
            self.service.login(
                UserLoginRequest(
                    email="tester@example.com",
                    password="wrongpass",
                )
            )

        self.assertEqual(context.exception.status_code, 401)
        self.assertEqual(context.exception.detail, "邮箱或密码错误。")

    def test_update_profile_updates_display_name(self) -> None:
        response = self.service.register(
            UserRegisterRequest(
                email="tester@example.com",
                password="secret123",
                display_name="Tester",
            )
        )
        user = self.repository.get_by_id(response.user.id)

        updated = self.service.update_profile(
            user,
            UserProfileUpdateRequest(display_name="New Name"),
        )

        self.assertEqual(updated.display_name, "New Name")

    def test_update_profile_rejects_wrong_current_password(self) -> None:
        response = self.service.register(
            UserRegisterRequest(
                email="tester@example.com",
                password="secret123",
                display_name="Tester",
            )
        )
        user = self.repository.get_by_id(response.user.id)

        with self.assertRaises(HTTPException) as context:
            self.service.update_profile(
                user,
                UserProfileUpdateRequest(
                    display_name="Tester",
                    current_password="wrongpass",
                    new_password="newsecret123",
                ),
            )

        self.assertEqual(context.exception.status_code, 400)
        self.assertEqual(context.exception.detail, "当前密码不正确。")


if __name__ == "__main__":
    unittest.main()
