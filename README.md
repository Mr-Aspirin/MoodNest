# 心晴——情绪日记与智能安慰助手（MoodNest）

“心晴（MoodNest）”是一款面向日常情绪管理的移动应用，旨在帮助用户记录情绪、理解情绪并获得及时的陪伴式反馈。系统以内置的情绪陪伴智能体 Mood 为核心，接收用户输入的日记文本、心情评分和情绪标签，结合用户历史记录，对当前情绪进行综合理解，并生成个性化安慰话术与简单建议，帮助用户逐步形成持续记录和自我调节的习惯。

## 功能模块

1. 情绪记录模块  
   支持用户通过文字、心情评分、标签等方式记录每日情绪状态和生活感受。

2. 情绪陪伴智能体模块  
   作为系统核心智能模块，负责理解用户输入内容，结合历史记录分析当前情绪类型、情绪强度和可能原因，并进一步生成安慰话术、鼓励内容和简单调节建议，实现“分析 + 安慰”一体化处理。

3. 历史查看模块  
   支持用户按日期查看以往的情绪日记、智能体分析结果和安慰内容，便于回顾个人情绪变化过程。

4. 趋势统计模块  
   以图表方式展示一段时间内的心情评分变化和情绪波动趋势，并结合主情绪、平均分等信息给出简要洞察，帮助用户了解自身心理状态变化规律。

5. 提醒模块  
   支持用户设置定时提醒，按固定时间提示记录心情，帮助养成持续记录的习惯。

## 技术方案

本项目采用客户端与服务端分离的系统架构。客户端负责用户交互、数据展示和本地提醒，服务端负责业务处理、数据存储以及智能体调用，整体实现情绪记录、情绪分析、安慰反馈和趋势追踪等功能。

### 1. 客户端方案

客户端采用 Android Studio 作为开发环境，使用 Kotlin 语言进行原生 Android 开发，界面层采用 Jetpack Compose 与 Material 3 实现。整体架构采用 MVVM 模式，将界面展示、状态管理和数据处理分离，提升代码的可维护性与可扩展性。客户端通过 Retrofit 与服务端进行接口通信，使用 Room 缓存情绪记录，使用 DataStore 保存登录态、提醒配置和偏好设置，并通过 AlarmManager、BroadcastReceiver 与本地通知实现每日提醒功能。

### 2. 服务端方案

服务端采用 FastAPI 框架开发，向客户端提供 RESTful API 接口。服务端主要负责情绪日记的接收与存储、历史记录查询、趋势统计计算以及智能体调用。数据库采用 MySQL 存储用户信息、情绪记录、分析结果和提醒配置，并通过 SQLAlchemy 实现数据持久化管理。

### 3. 智能体实现方案

系统采用单智能体架构，以情绪陪伴智能体为核心。服务端在接收到用户提交的日记文本、心情评分和标签后，结合近期历史记录组织上下文信息，并调用智能体完成情绪理解、情绪强度判断和安慰内容生成。最终输出情绪类型、情绪强度、安慰话术和简单建议等结果，并返回客户端进行展示。

当前服务端已基于 LangChain 完成标准化封装，包含：

- 基于提示模板的情绪分析链
- 基于历史记录的上下文构建
- history summarization 历史摘要链，用于压缩上下文并避免提示词越来越长
- LLM 适配层，对 DeepSeek 官方 API 做统一封装

### 4. 面向对象设计与设计模式

本项目在客户端重点体现面向对象设计思想和设计模式应用。客户端采用 MVVM、Repository、Observer、Strategy 和 Singleton 等设计模式，实现界面逻辑、状态更新和数据访问的解耦。服务端采用分层设计思想，并结合 Service Layer、Repository 和 Adapter 等模式，对业务逻辑、数据访问和智能体调用进行封装，从而提高系统的可维护性、扩展性和复用性。

## 项目结构

```text
MoodNest/
├─ client/                         Android 客户端
│  └─ app/
│     └─ src/main/java/com/moodnest/app/
│        ├─ core/                  应用容器、ViewModel 工厂
│        ├─ data/                  本地缓存、远程接口、Repository
│        ├─ model/                 客户端数据模型
│        ├─ ui/                    Compose 页面、组件、主题
│        └─ worker/                AlarmManager 提醒与通知链路
└─ server/                         FastAPI 服务端
   ├─ alembic/                     数据库迁移脚本
   ├─ app/
   │  ├─ api/                      路由、依赖、序列化
   │  ├─ chains/                   LangChain 链、上下文与摘要
   │  ├─ core/                     配置、数据库、日志
   │  ├─ llm/                      DeepSeek 适配层
   │  ├─ models/                   SQLAlchemy 模型
   │  ├─ prompts/                  Prompt 模板
   │  ├─ repositories/             数据访问层
   │  ├─ schemas/                  Pydantic 模型
   │  └─ services/                 业务服务层
   ├─ tests/                       服务端单元测试
   ├─ create_database.py           只负责创建数据库
   ├─ seed_demo_data.py            可选演示数据脚本
   └─ run.py                       只负责启动服务
```

## 开发环境

### 服务端

- Python `3.14.5`
- MySQL `8.x`
- 默认服务端端口 `8000`
- DeepSeek 官方 API

在 `server/.env` 中配置环境变量，可参考 `server/.env.example`：

- `APP_NAME`
- `APP_ENV`
- `APP_HOST`
- `APP_PORT`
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

默认 `.env.example` 已与当前项目约定对齐：

- MySQL 地址：`localhost:3306`
- MySQL 用户：`root`
- 默认库名：`moodnest`
- 模型：`deepseek-v4-flash`
- thinking：`false`

### 客户端

- Android Studio
- Android 模拟器或真机
- Android SDK
- 客户端默认通过 `http://10.0.2.2:8000/` 访问本地服务端

## 标准初始化流程

### 1. 创建数据库

```powershell
cd server
python create_database.py
```

作用：

- 只创建 `MYSQL_DATABASE` 指定的数据库
- 不建表
- 可重复执行

### 2. 执行数据库迁移

```powershell
cd server
alembic upgrade head
```

作用：

- 按 Alembic 迁移脚本创建当前所有表
- 如果以后新增迁移脚本，也通过这条命令继续升级

### 3. 可选：插入演示数据

```powershell
cd server
python seed_demo_data.py
```

作用：

- 创建或复用固定演示账号
- 重建这两个演示账号对应的提醒配置与情绪记录
- 自动生成最近多天、带明显波动趋势的记录数据，便于直接查看趋势图
- 不会删除其他真实账号的数据

默认演示账号：

- `demo1@example.com` / `secret123`
- `demo2@example.com` / `secret123`

其中 `demo1@example.com` 会包含一组最近 14 天左右的连续情绪记录，用于展示趋势页、历史页和智能分析结果；`demo2@example.com` 则保留较少记录，便于测试普通新用户视角。

### 4. 启动服务端

```powershell
cd server
python run.py
```

作用：

- 只启动 FastAPI 服务
- 默认监听 `0.0.0.0:8000`
- 开发环境下会开启自动重载

### 5. 构建客户端

```powershell
cd client
.\gradlew.bat :app:assembleDebug
```

Debug APK 输出路径：

`client/app/build/outputs/apk/debug/app-debug.apk`

## 一次性启动顺序

```powershell
cd server
python create_database.py
alembic upgrade head
python seed_demo_data.py
python run.py
```

如果你只想初始化空库而不导入演示数据，第 3 步可以跳过。

## 服务端测试

```powershell
cd server
python -m unittest discover -s tests
```

作用：

- 自动发现 `server/tests/` 下的单元测试
- 用于验证认证、情绪分析、上下文摘要、仓储与服务层逻辑

## 当前已实现能力

- 登录、注册、获取当前用户
- 情绪记录创建、历史查询、历史删除
- 昵称修改、密码修改
- 每日提醒配置同步
- LangChain 情绪分析链
- 历史摘要链与上下文压缩
- 趋势统计接口
- Android 本地通知提醒与开机后重设提醒

## 当前客户端实现说明

- 登录、注册后，JWT 与当前用户信息保存在 DataStore 中。
- 情绪记录列表会同步到 Room，作为本地缓存使用。
- 趋势页当前展示的是“结论卡片 + 评分趋势图”；服务端仍返回情绪分布数据，但客户端页面目前未单独展示该图块。
- 历史页支持按日期选择查看，并可删除记录，删除会联动服务端接口。
- 设置页支持修改昵称、修改密码，以及同步提醒时间与开关。
- Android 13 及以上版本首次进入应用时会请求通知权限；未授权时不会实际弹出提醒通知。
- 定时提醒当前基于 `AlarmManager + BroadcastReceiver + Notification`，不是 `WorkManager` 主链路。

## 主要接口

- `POST /api/auth/register`
- `POST /api/auth/login`
- `GET /api/auth/me`
- `PUT /api/auth/me`
- `GET /api/entries`
- `POST /api/entries`
- `DELETE /api/entries/{entry_id}`
- `GET /api/entries/trends`
- `GET /api/reminders`
- `PUT /api/reminders`
