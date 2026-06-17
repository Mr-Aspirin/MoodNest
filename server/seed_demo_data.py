from __future__ import annotations

from dataclasses import dataclass
from datetime import datetime, time, timedelta

from sqlalchemy import delete

from app.core.config import get_settings
from app.core.database import SessionLocal
from app.models.analysis import EmotionAnalysis
from app.models.entry import MoodEntry
from app.models.reminder import ReminderSetting
from app.models.user import User
from app.repositories.user_repository import UserRepository
from app.services.auth_service import AuthService


DEMO_PASSWORD = "secret123"


@dataclass(frozen=True)
class DemoEntrySeed:
    days_ago: int
    hour: int
    minute: int
    mood_score: int
    emotion_tags: list[str]
    content: str
    primary_emotion: str
    intensity: str
    probable_causes: list[str]
    comfort_message: str
    suggestions: list[str]
    summary: str


def main() -> None:
    settings = get_settings()
    db = SessionLocal()
    user_repository = UserRepository(db)
    auth_service = AuthService(settings, user_repository)

    try:
        demo_users = ensure_demo_users(user_repository, auth_service)
        reset_demo_data(db, [user.id for user in demo_users.values()])

        create_demo_entries(db, demo_users["demo1@example.com"], build_demo_one_entries())
        create_demo_entries(db, demo_users["demo2@example.com"], build_demo_two_entries())
        create_demo_reminders(db, demo_users)

        db.commit()
        print("Demo seed completed.")
        print("Demo accounts:")
        print(f"- demo1@example.com / {DEMO_PASSWORD}")
        print(f"- demo2@example.com / {DEMO_PASSWORD}")
    except Exception:
        db.rollback()
        raise
    finally:
        db.close()


def ensure_demo_users(user_repository: UserRepository, auth_service: AuthService) -> dict[str, User]:
    demo_profiles = [
        ("demo1@example.com", "晴晴"),
        ("demo2@example.com", "小宇"),
    ]
    demo_users: dict[str, User] = {}

    for email, display_name in demo_profiles:
        existing = user_repository.get_by_email(email)
        if existing is None:
            existing = user_repository.create(
                email=email,
                display_name=display_name,
                password_hash=auth_service.password_context.hash(DEMO_PASSWORD),
            )
        demo_users[email] = existing

    return demo_users


def reset_demo_data(db, user_ids: list[int]) -> None:
    if not user_ids:
        return

    db.execute(delete(ReminderSetting).where(ReminderSetting.user_id.in_(user_ids)))

    entry_ids = list(
        db.scalars(
            db.query(MoodEntry.id)
            .filter(MoodEntry.user_id.in_(user_ids))
            .statement
        )
    )
    if entry_ids:
        db.execute(delete(EmotionAnalysis).where(EmotionAnalysis.entry_id.in_(entry_ids)))
    db.execute(delete(MoodEntry).where(MoodEntry.user_id.in_(user_ids)))
    db.flush()


def create_demo_entries(db, user: User, entry_seeds: list[DemoEntrySeed]) -> None:
    anchor_date = datetime.now().date()
    for seed in entry_seeds:
        entry_date = anchor_date - timedelta(days=seed.days_ago)
        created_at = datetime.combine(entry_date, time(hour=seed.hour, minute=seed.minute))
        entry = MoodEntry(
            user_id=user.id,
            content=seed.content,
            mood_score=seed.mood_score,
            emotion_tags=seed.emotion_tags,
            created_at=created_at,
            analysis=EmotionAnalysis(
                primary_emotion=seed.primary_emotion,
                intensity=seed.intensity,
                probable_causes=seed.probable_causes,
                comfort_message=seed.comfort_message,
                suggestions=seed.suggestions,
                summary=seed.summary,
            ),
        )
        db.add(entry)


def create_demo_reminders(db, demo_users: dict[str, User]) -> None:
    db.add(
        ReminderSetting(
            user_id=demo_users["demo1@example.com"].id,
            hour=21,
            minute=0,
            enabled=True,
            label="记录一下今天的心情",
        )
    )
    db.add(
        ReminderSetting(
            user_id=demo_users["demo2@example.com"].id,
            hour=20,
            minute=30,
            enabled=False,
            label="留给自己一分钟",
        )
    )


def build_demo_one_entries() -> list[DemoEntrySeed]:
    return [
        DemoEntrySeed(
            days_ago=13,
            hour=21,
            minute=10,
            mood_score=3,
            emotion_tags=["低落", "疲惫"],
            content="今天事情堆在一起，感觉一直在赶，晚上安静下来时才发现自己已经很累了。",
            primary_emotion="低落",
            intensity="中",
            probable_causes=["任务密集带来消耗感", "缺少完整休息时间"],
            comfort_message="这更像是累积疲惫后的低电量，不是你做得不够好。",
            suggestions=["今晚尽量提前休息", "明天先只盯住一件最重要的事"],
            summary="最近起点偏低，主要是被连续事务压住了节奏。",
        ),
        DemoEntrySeed(
            days_ago=12,
            hour=22,
            minute=5,
            mood_score=4,
            emotion_tags=["烦躁", "压抑"],
            content="白天沟通反复修改，心里一直绷着，明明事情在推进，却还是有点烦。",
            primary_emotion="烦躁",
            intensity="中",
            probable_causes=["反复沟通带来挫败感", "期待和结果有落差"],
            comfort_message="烦躁往往是在努力配合很多事时冒出来的，它不是无理取闹。",
            suggestions=["把最卡的一点单独写下来", "睡前做一次深呼吸放松"],
            summary="情绪仍偏紧，但已经开始看见具体卡点。",
        ),
        DemoEntrySeed(
            days_ago=11,
            hour=20,
            minute=40,
            mood_score=5,
            emotion_tags=["平静", "踏实"],
            content="今天终于能按自己的节奏做事，没有那么赶，心里比前两天稳一些。",
            primary_emotion="平静",
            intensity="低",
            probable_causes=["任务节奏恢复可控", "完成感开始积累"],
            comfort_message="能重新找到节奏，本身就是一种很值得珍惜的回稳。",
            suggestions=["保留今天有效的安排方式", "给自己留一点放松时间"],
            summary="状态开始回稳，情绪从绷紧转向平静。",
        ),
        DemoEntrySeed(
            days_ago=10,
            hour=21,
            minute=20,
            mood_score=6,
            emotion_tags=["轻松", "踏实"],
            content="下午把拖延的事项处理掉以后，心里轻了不少，也更愿意想接下来的安排。",
            primary_emotion="轻松",
            intensity="中",
            probable_causes=["积压事务得到处理", "对后续计划更有掌控感"],
            comfort_message="那种轻下来的一刻很真实，你正在慢慢把自己拉回舒服的位置。",
            suggestions=["把今天完成的事记下来", "趁状态还在时整理明天计划"],
            summary="从回稳走向轻松，开始重新感到有掌控感。",
        ),
        DemoEntrySeed(
            days_ago=9,
            hour=22,
            minute=0,
            mood_score=7,
            emotion_tags=["轻松", "期待"],
            content="和朋友聊了聊最近的状态，感觉被理解了，心情明显舒展开来。",
            primary_emotion="轻松",
            intensity="中",
            probable_causes=["获得情绪支持", "表达后的释放感"],
            comfort_message="被理解带来的松弛感很珍贵，你并不是一个人在扛。",
            suggestions=["把这份被理解的感觉记住", "有需要时继续主动表达"],
            summary="情绪明显抬升，陪伴感带来了舒展。",
        ),
        DemoEntrySeed(
            days_ago=8,
            hour=21,
            minute=35,
            mood_score=8,
            emotion_tags=["开心", "轻松"],
            content="今天整体很顺，工作结束后还有余力做自己喜欢的小事，久违地觉得一天挺完整。",
            primary_emotion="开心",
            intensity="中",
            probable_causes=["事务进展顺畅", "下班后仍保有个人空间"],
            comfort_message="这种完整感很有力量，它说明你不是只在完成任务，也在好好过一天。",
            suggestions=["延续今天的节奏", "睡前想一件今天最满意的小事"],
            summary="趋势来到高点，开始体验到较稳定的轻快感。",
        ),
        DemoEntrySeed(
            days_ago=7,
            hour=20,
            minute=50,
            mood_score=7,
            emotion_tags=["平静", "满足"],
            content="今天没有特别大的起伏，但这种平稳和有序让我觉得很安心。",
            primary_emotion="平静",
            intensity="低",
            probable_causes=["生活节奏保持稳定", "没有突发打断带来的消耗"],
            comfort_message="不是每一天都要很高昂，稳定本身就是一种舒服的好状态。",
            suggestions=["继续保持规律作息", "给自己一个小小奖励"],
            summary="进入稳定平台期，整体状态温和而舒服。",
        ),
        DemoEntrySeed(
            days_ago=6,
            hour=22,
            minute=10,
            mood_score=6,
            emotion_tags=["疲惫", "平静"],
            content="今天事情稍微多了一点，晚上有点累，不过没有前阵子那种被压住的感觉。",
            primary_emotion="疲惫",
            intensity="中",
            probable_causes=["工作量增加", "恢复期仍有体力消耗"],
            comfort_message="累并不一定意味着状态变差，也可能只是今天真的用掉了很多能量。",
            suggestions=["明天上午别排太满", "早点休息补一补元气"],
            summary="中途有些波动，但总体仍在比较稳的区间内。",
        ),
        DemoEntrySeed(
            days_ago=5,
            hour=21,
            minute=0,
            mood_score=5,
            emotion_tags=["平静", "疲惫"],
            content="今天更想安静一点，没有太多表达欲，像是在给自己留一个缓冲带。",
            primary_emotion="平静",
            intensity="低",
            probable_causes=["需要恢复独处时间", "前几天持续输出后的回收期"],
            comfort_message="想安静下来并不是退步，而是在给自己做自然的整理。",
            suggestions=["少安排一点社交", "做一件低耗能但喜欢的小事"],
            summary="出现一段回落，但情绪更像收一收，而不是失控下滑。",
        ),
        DemoEntrySeed(
            days_ago=4,
            hour=20,
            minute=45,
            mood_score=6,
            emotion_tags=["踏实", "平静"],
            content="把一些细碎事情慢慢处理完，虽然不算兴奋，但会觉得今天过得挺扎实。",
            primary_emotion="踏实",
            intensity="低",
            probable_causes=["琐事得到清理", "生活感重新变得具体"],
            comfort_message="踏实感往往来得安静，但它很能托住人。",
            suggestions=["保留这种小步推进的节奏", "别急着要求自己立刻更高昂"],
            summary="状态止跌回升，开始重新站稳。",
        ),
        DemoEntrySeed(
            days_ago=3,
            hour=21,
            minute=15,
            mood_score=7,
            emotion_tags=["轻松", "满足"],
            content="今天心里比较通透，做事和休息都比较顺，终于有点像自己喜欢的节奏了。",
            primary_emotion="轻松",
            intensity="中",
            probable_causes=["节奏与预期一致", "任务和休息得到了平衡"],
            comfort_message="能重新回到自己舒服的节奏，是一件很值得高兴的事。",
            suggestions=["继续维持工作和休息的边界", "记住今天最舒服的那一刻"],
            summary="最近几天再次向上，整体感受更轻了。",
        ),
        DemoEntrySeed(
            days_ago=2,
            hour=21,
            minute=30,
            mood_score=8,
            emotion_tags=["开心", "期待"],
            content="今天做成了一件一直想推进的小事，结束时会真切地觉得有成就感。",
            primary_emotion="开心",
            intensity="中",
            probable_causes=["重要事项取得进展", "自我效能感被重新点亮"],
            comfort_message="成就感不是偶然掉下来的，它来自你这段时间一点点攒出来的努力。",
            suggestions=["把这次推进的经验记下来", "允许自己好好高兴一下"],
            summary="近期状态进入明显上升段，成就感开始带来稳定正反馈。",
        ),
        DemoEntrySeed(
            days_ago=1,
            hour=22,
            minute=0,
            mood_score=7,
            emotion_tags=["平静", "满足"],
            content="今天没有特别大的事件，但整个人是松的，也更能看到最近其实在慢慢变好。",
            primary_emotion="满足",
            intensity="低",
            probable_causes=["整体状态趋于稳定", "对近期变化有更清晰的感受"],
            comfort_message="能看见自己在变好，本身就是很温柔也很有力量的一件事。",
            suggestions=["继续保持记录", "把最近对自己有帮助的习惯留住"],
            summary="近两周总体从低位回升到稳定偏好的状态。",
        ),
        DemoEntrySeed(
            days_ago=0,
            hour=9,
            minute=15,
            mood_score=8,
            emotion_tags=["期待", "轻松"],
            content="今天早上起床时心里比较亮，虽然还有事要做，但会觉得今天值得期待。",
            primary_emotion="期待",
            intensity="中",
            probable_causes=["休息恢复得不错", "对今天有清晰可执行的安排"],
            comfort_message="这种带着一点期待开始一天的感觉很可贵，说明你正在和生活重新靠近。",
            suggestions=["先完成今天最重要的一件事", "保留这份轻盈感，不用把一天塞太满"],
            summary="趋势延续在较好的区间，整体情绪更轻、更稳。",
        ),
    ]


def build_demo_two_entries() -> list[DemoEntrySeed]:
    return [
        DemoEntrySeed(
            days_ago=4,
            hour=20,
            minute=20,
            mood_score=8,
            emotion_tags=["期待", "开心"],
            content="第一次开始认真记录情绪，居然会有一点仪式感，觉得这件事挺有意思。",
            primary_emotion="期待",
            intensity="中",
            probable_causes=["对新习惯有新鲜感", "开始关注自己内在状态"],
            comfort_message="愿意开始记录，本身就是在认真照顾自己。",
            suggestions=["不用写很多，真实就好", "连续记录几天看看变化"],
            summary="作为新用户，开端轻快而积极。",
        ),
        DemoEntrySeed(
            days_ago=2,
            hour=21,
            minute=5,
            mood_score=6,
            emotion_tags=["平静", "踏实"],
            content="今天没有什么特别的波动，但记录一下，会觉得一天更完整。",
            primary_emotion="平静",
            intensity="低",
            probable_causes=["日常节奏平稳", "开始形成轻量记录习惯"],
            comfort_message="平平稳稳地过一天，也是一种很好的状态。",
            suggestions=["继续保持低负担记录", "留意一天里最舒服的片刻"],
            summary="新手阶段已经开始建立稳定感。",
        ),
        DemoEntrySeed(
            days_ago=0,
            hour=8,
            minute=50,
            mood_score=7,
            emotion_tags=["轻松", "期待"],
            content="今天准备继续试着记录，希望慢慢更懂自己一点。",
            primary_emotion="轻松",
            intensity="中",
            probable_causes=["对记录形成正向预期", "感受到自我关注带来的轻松"],
            comfort_message="你已经在用很温柔的方式靠近自己了，这很难得。",
            suggestions=["先写下今天最明显的感受", "允许自己慢慢来"],
            summary="新用户趋势平稳向上，适合演示基础功能。",
        ),
    ]


if __name__ == "__main__":
    main()
