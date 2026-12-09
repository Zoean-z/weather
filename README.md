# 晴语天气（SkyWhisper）——《移动应用开发》课程设计

本项目为《移动应用开发》课程设计 **题目 1：天气查询系统开发** 的工程仓库。

- **客户端平台**：Android（Kotlin + Jetpack Compose，目标测试环境 Android 11.0 / API 30）
- **后端服务**：Python FastAPI + SQLite（提供城市实景图片共享与大模型 AI 生活建议代理）
- **核心特性**：多城市实时天气查询、24h/7d Canvas 趋势图与动态天气背景、Room (SQLite) 离线缓存、多用户城市实景图共享社区、大语言模型智能生活建议、极端天气预警通知。

---

## 文档目录

所有前期软件工程规范文档已统一整理至 `docs/` 目录：

1. [01-需求分析说明书.md](./docs/01-需求分析说明书.md) —— 项目背景、功能需求（基本+扩展+创新）、非功能需求、固定答辩问题映射与 3 人分工建议。
2. [02-技术选型与架构设计.md](./docs/02-技术选型与架构设计.md) —— 客户端/后端/第三方服务技术栈选型、系统总体架构图、MVVM+UDF 数据流时序图、目录结构与编码协作规范。
3. [03-数据库设计说明书.md](./docs/03-数据库设计说明书.md) —— 客户端 Room (SQLite) 与服务端 SQLite ER 图、表结构明细、索引与离线缓存一致性策略。
4. [04-API接口设计文档.md](./docs/04-API接口设计文档.md) —— 外部和风天气 API 对接说明、自建 FastAPI RESTful API 接口契约（鉴权/实景上传/点赞/AI建议）及 LLM Prompt 降级规范。
5. [05-UI界面原型与交互设计.md](./docs/05-UI界面原型与交互设计.md) —— 页面导航流、核心界面线框拆解、动态天气主题与动效规范。
6. [06-项目开发计划与测试方案.md](./docs/06-项目开发计划与测试方案.md) —— 阶段排期、API 30 核心测试用例表、固定答辩问题应答指南及课程设计报告映射。
7. **[07-并行开发代码契约与防冲突规范.md](./docs/07-并行开发代码契约与防冲突规范.md)**（⭐ **三人并行开发 & AI 协作必读**）—— 冻结的 Kotlin Domain Model、Repository 接口签名、文件归属权矩阵及给 B/C 组员 AI 的专用提示词。

---

## 工程结构与并行开发指南（组员与 AI 必读）

> **⚠️ 组员及 AI 编程助手请先阅读 [AGENTS.md](./AGENTS.md) 与 [docs/07-并行开发代码契约与防冲突规范.md](./docs/07-并行开发代码契约与防冲突规范.md)！**  
> 根目录已配置 `AGENTS.md`、`CLAUDE.md`、`.cursorrules`，主流 AI 工具打开本项目会自动读取协作红线。

```text
├── AGENTS.md / CLAUDE.md / .cursorrules   # AI 助手自动读取的防冲突红线规范
├── docs/                                  # 01~07 全套软件工程设计与契约文档
├── android-app/                           # Android 客户端（已初始化 Gradle + 冻结契约 + Mock 数据）
└── backend-server/                        # FastAPI 后端服务目录（成员 C 专属）
```

### 组员快速开工步骤
```bash
git clone https://github.com/Zoean-z/weather.git
cd weather

# 成员 B（Room 离线数据库 + 和风天气网络层 + 预警通知）
git checkout -b feat/data-weather-room

# 成员 C（FastAPI 后端 + 实景共享与 AI 建议仓库）
git checkout -b feat/backend-community-ai
```
切分支后，直接把 `docs/07-并行开发代码契约与防冲突规范.md` 第 5 节的对应提示词发给自己的 AI 即可零冲突开工。
