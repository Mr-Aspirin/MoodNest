import unittest

from fastapi import HTTPException

from app.services.entry_service import MoodEntryService


class FakeRepository:
    def __init__(self, entry=None):
        self.entry = entry
        self.deleted = False

    def get_by_id(self, user, entry_id):
        return self.entry if self.entry and self.entry["id"] == entry_id and self.entry["user_id"] == user.id else None

    def delete(self, entry):
        self.deleted = True


class FakeUser:
    def __init__(self, user_id: int):
        self.id = user_id


class EntryServiceTests(unittest.TestCase):
    def test_delete_entry_removes_owned_entry(self) -> None:
        repository = FakeRepository(entry={"id": 12, "user_id": 3})
        service = MoodEntryService(repository, None, None, None)

        service.delete_entry(FakeUser(3), 12)

        self.assertTrue(repository.deleted)

    def test_delete_entry_rejects_missing_entry(self) -> None:
        repository = FakeRepository(entry=None)
        service = MoodEntryService(repository, None, None, None)

        with self.assertRaises(HTTPException) as context:
            service.delete_entry(FakeUser(3), 12)

        self.assertEqual(context.exception.status_code, 404)
        self.assertEqual(context.exception.detail, "记录不存在或已删除。")


if __name__ == "__main__":
    unittest.main()
