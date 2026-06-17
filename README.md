# MoodNest

心晴（MoodNest）是一个面向日常情绪管理的移动应用项目，包含 Android 客户端与 FastAPI 服务端。

## 技术栈

- `client/`：Kotlin、Jetpack Compose、MVVM、Retrofit、Room、DataStore、WorkManager
- `server/`：FastAPI、SQLAlchemy、MySQL、LangChain、DeepSeek

## 当前功能

- 情绪记录：文字、评分、标签提交
- 智能陪伴：基于 LangChain 的情绪分析链与历史摘要链
- 历史查看：支持按日期查询情绪日记与分析结果
- 趋势统计：近 7 / 14 / 30 天评分走势和情绪分布
- 提醒模块：本地通知提醒 + 服务端提醒配置
- 账号体系：登录、注册、JWT 鉴权、按用户隔离数据

## 项目结构

```text
client/
  app/                 Android 客户端源码

server/
  app/
    api/               FastAPI 路由
    chains/            LangChain 分析链与摘要链
    core/              配置、数据库、日志
    llm/               模型适配层
    models/            SQLAlchemy 模型
    prompts/           Prompt 模板
    repositories/      数据访问层
    schemas/           Pydantic 模型
    services/          业务服务层
  tests/               服务端单元测试
```

## 环境准备

### 服务端

- Python `3.14`
- MySQL `8.x`

在 `server/.env` 中配置环境变量，可参考 `server/.env.example`：

- `MYSQL_HOST`
- `MYSQL_PORT`
- `MYSQL_USER`
- `MYSQL_PASSWORD`
- `MYSQL_DATABASE`
- `DEEPSEEK_API_KEY`
- `DEEPSEEK_BASE_URL`
- `DEEPSEEK_MODEL`
- `DEEPSEEK_ENABLE_THINKING`
- `JWT_SECRET_KEY`
- `JWT_ALGORITHM`
- `JWT_ACCESS_TOKEN_EXPIRE_MINUTES`

### 客户端

- Android Studio
- Android SDK
- 一个可用的 Android 模拟器或真机

客户端默认通过 `http://10.0.2.2:8000/` 访问本地服务端，这个地址适用于 Android 模拟器。

## 运行方式

### 1. 创建数据库

```powershell
cd server
python create_database.py
```

### 2. 执行数据库迁移

```powershell
cd server
alembic upgrade head
```

### 3. 可选：插入演示数据

```powershell
cd server
python seed_demo_data.py
```

默认会创建两个演示账号：

- `demo1@example.com` / `secret123`
- `demo2@example.com` / `secret123`

脚本只会在当前库里还没有用户时插入演示数据，重复执行不会重复灌入。

### 4. 启动服务端

```powershell
cd server
python run.py
```

默认监听端口为 `8000`。

### 5. 构建客户端

```powershell
cd client
.\gradlew.bat :app:assembleDebug
```

Debug APK 输出路径：

`client/app/build/outputs/apk/debug/app-debug.apk`

## 服务端测试

```powershell
cd server
python -m unittest discover -s tests
```

## 标准开发流程

```powershell
cd server
python create_database.py
alembic upgrade head
python seed_demo_data.py   # 可选
python run.py
```

## 主要接口

- `POST /api/auth/register`
- `POST /api/auth/login`
- `GET /api/auth/me`
- `GET /api/entries`
- `POST /api/entries`
- `GET /api/entries/trends`
- `GET /api/reminders`
- `PUT /api/reminders`
