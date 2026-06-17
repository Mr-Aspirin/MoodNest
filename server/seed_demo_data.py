from datetime import datetime, timedelta

from app.core.database import SessionLocal
from app.models.analysis import EmotionAnalysis
from app.models.entry import MoodEntry
from app.models.reminder import ReminderSetting
from app.repositories.user_repository import UserRepository
from app.services.auth_service import AuthService
from app.core.config import get_settings


def main() -> None:
    settings = get_settings()
    db = SessionLocal()
    user_repository = UserRepository(db)
    auth_service = AuthService(settings, user_repository)

    try:
        if user_repository.count_users() > 0:
            print("Demo seed skipped: users already exist.")
            return

        user_one = user_repository.create(
            email="demo1@example.com",
            display_name="Demo One",
            password_hash=auth_service.password_context.hash("secret123"),
        )
        user_two = user_repository.create(
            email="demo2@example.com",
            display_name="Demo Two",
            password_hash=auth_service.password_context.hash("secret123"),
        )

        entries = [
            MoodEntry(
                user_id=user_one.id,
                content="今天把积压的任务整理出来之后，心里轻松了一些。",
                mood_score=7,
                emotion_tags=["轻松", "踏实"],
                created_at=datetime.now() - timedelta(days=2),
                analysis=EmotionAnalysis(
                    primary_emotion="轻松",
                    intensity="中",
                    probable_causes=["任务整理后压力下降", "对接下来的安排更清楚了"],
                    comfort_message="你在把混乱慢慢理顺，这份轻松来得很自然。",
                    suggestions=["给自己留 10 分钟散步", "把明天最重要的一件事单独记下来"],
                    summary="你正在从压力里抽身出来，状态在回稳。",
                ),
            ),
            MoodEntry(
                user_id=user_one.id,
                content="今天会议很多，有点疲惫，但项目推进得还算顺利。",
                mood_score=6,
                emotion_tags=["疲惫", "平稳"],
                created_at=datetime.now() - timedelta(days=1),
                analysis=EmotionAnalysis(
                    primary_emotion="疲惫",
                    intensity="中",
                    probable_causes=["连续会议消耗精力", "仍保持对进展的掌控感"],
                    comfort_message="累不代表做得不够，很多时候只是今天真的已经很满了。",
                    suggestions=["今晚早点休息", "睡前少看一会儿屏幕"],
                    summary="疲惫感比较明显，但整体仍在可控范围内。",
                ),
            ),
            MoodEntry(
                user_id=user_two.id,
                content="刚注册进来，先留一条示例记录。",
                mood_score=8,
                emotion_tags=["期待"],
                created_at=datetime.now(),
                analysis=EmotionAnalysis(
                    primary_emotion="期待",
                    intensity="中",
                    probable_causes=["对新工具有新鲜感", "愿意开始做情绪记录"],
                    comfort_message="开始记录本身就是很好的照顾自己。",
                    suggestions=["连续记录 3 天看看变化", "不用追求写很多，真实就好"],
                    summary="你带着一点期待开始，这会是个不错的起点。",
                ),
            ),
        ]

        for entry in entries:
            db.add(entry)

        db.add(
            ReminderSetting(
                user_id=user_one.id,
                hour=21,
                minute=0,
                enabled=True,
                label="记录一下今天的心情",
            )
        )
        db.add(
            ReminderSetting(
                user_id=user_two.id,
                hour=20,
                minute=30,
                enabled=False,
                label="留给自己一分钟",
            )
        )

        db.commit()
        print("Demo seed completed.")
    finally:
        db.close()


if __name__ == "__main__":
    main()
