from sqlalchemy import inspect, text
from sqlalchemy.engine import Engine


def sync_schema(engine: Engine) -> None:
    inspector = inspect(engine)
    existing_tables = set(inspector.get_table_names())

    with engine.begin() as connection:
        if "users" not in existing_tables:
            connection.execute(
                text(
                    """
                    CREATE TABLE users (
                        id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
                        email VARCHAR(255) NOT NULL UNIQUE,
                        display_name VARCHAR(100) NOT NULL,
                        password_hash VARCHAR(255) NOT NULL,
                        is_active BOOLEAN NOT NULL DEFAULT TRUE,
                        created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
                    ) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci
                    """
                )
            )
            connection.execute(text("CREATE INDEX ix_users_email ON users (email)"))

        if "mood_entries" in existing_tables:
            mood_entry_columns = {column["name"] for column in inspector.get_columns("mood_entries")}
            if "user_id" not in mood_entry_columns:
                connection.execute(text("ALTER TABLE mood_entries ADD COLUMN user_id INT NULL"))
                connection.execute(text("CREATE INDEX ix_mood_entries_user_id ON mood_entries (user_id)"))
                connection.execute(
                    text(
                        "ALTER TABLE mood_entries "
                        "ADD CONSTRAINT fk_mood_entries_user_id FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL"
                    )
                )

        if "reminder_settings" in existing_tables:
            reminder_columns = {column["name"] for column in inspector.get_columns("reminder_settings")}
            if "user_id" not in reminder_columns:
                connection.execute(text("ALTER TABLE reminder_settings ADD COLUMN user_id INT NULL"))
                connection.execute(text("CREATE INDEX ix_reminder_settings_user_id ON reminder_settings (user_id)"))
                connection.execute(
                    text(
                        "ALTER TABLE reminder_settings "
                        "ADD CONSTRAINT fk_reminder_settings_user_id FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL"
                    )
                )
