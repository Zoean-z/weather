# SkyWhisper（晴语天气）—— AI 编程助手强制协作规范

> **所有在本仓库工作的 AI 编程助手（Antigravity / Cursor / Claude Code / Codex / Copilot 等）在编写或修改任何代码前，必须先阅读本文件与 `docs/07-并行开发代码契约与防冲突规范.md`！**

---

## 1. 先确认当前协助的成员身份

本仓库由 3 名同学并行开发，**动手写代码前请先向用户确认（或从当前 Git 分支判断）你正在协助哪位成员**：

- **成员 A**（分支 `feat/ui-frontend`）：负责 `android-app` 脚手架、全部 Jetpack Compose 前端 UI（`ui/**`）、主题动效、Canvas 图表、ViewModel 及 Mock 数据。
- **成员 B**（分支 `feat/data-weather-room`）：负责 Room 本地数据库（`data/local/**`）、和风天气 Retrofit 网络层（`data/remote/WeatherApiService.kt`、`dto/weather/**`）、`CityRepositoryImpl`、`WeatherRepositoryImpl`、`worker/WeatherAlertWorker.kt`。
- **成员 C**（分支 `feat/backend-community-ai`）：负责 Python FastAPI 后端（`backend-server/**`）、自建后端 Retrofit 网络层（`data/remote/BackendApiService.kt`、`dto/backend/**`）、`AuthRepositoryImpl`、`PhotoRepositoryImpl`、`AiAdviceRepositoryImpl`。

---

## 2. 绝对红线（严禁违反，防止 Git 冲突与联调失败）

1. **禁止擅自修改冻结契约文件**：
   - `android-app/app/src/main/java/com/skywhisper/weather/model/**`（全部领域模型）
   - `android-app/app/src/main/java/com/skywhisper/weather/data/repository/*Repository.kt`（5 个接口文件）
   - `android-app/app/src/main/java/com/skywhisper/weather/ui/navigation/Routes.kt`
2. **禁止越界修改他人文件**：
   - 成员 B 和成员 C **严禁修改** `build.gradle.kts`、`libs.versions.toml`、`AndroidManifest.xml`、`MainActivity.kt`、`SkyWhisperApp.kt`、`di/AppContainer.kt`、`ui/**`、`data/mock/**`。
   - 成员 B 只修改 `data/local/**`、`data/remote/WeatherApiService.kt`、`data/remote/dto/weather/**`、`data/repository/CityRepositoryImpl.kt`、`data/repository/WeatherRepositoryImpl.kt`、`worker/**`。
   - 成员 C 只修改 `backend-server/**`、`data/remote/BackendApiService.kt`、`data/remote/dto/backend/**`、`data/repository/AuthRepositoryImpl.kt`、`data/repository/PhotoRepositoryImpl.kt`、`data/repository/AiAdviceRepositoryImpl.kt`。
   - 如确需新增 Gradle 依赖或修改接口，请先告知成员 A 在 `main` 分支统一更新。
3. **强制代码注释规范（课程设计考核要求）**：
   - 每个类必须有中文 KDoc / Docstring 类注释。
   - 每个公开方法与关键私有方法必须有参数与返回值注释。
   - 核心业务逻辑必须有清晰行内注释。
4. **统一技术细节**：
   - 目标测试环境为 **Android 11.0 (API 30)**（`minSdk = 26`，`targetSdk = 34`），相册/拍照必须兼容分区存储（Content URI / FileProvider）。
   - **全系统时间戳统一为 13 位毫秒（`Long`, Epoch ms）**（客户端 Room、Domain Model、后端 FastAPI 返回的 `created_at` 均为毫秒）。
   - 实景图片 `imageUrl`：后端返回相对路径（如 `/uploads/xxx.jpg`），客户端 `PhotoRepositoryImpl` 在映射到 `LivePhoto` 时统一拼接 `BuildConfig.BACKEND_BASE_URL.trimEnd('/') + imageUrl`。
   - **严禁将真实 API Key 或 `.env` / `local.properties` 提交到 Git**。

---

## 3. 必读设计文档索引

- 并行开发契约与接口定义：`docs/07-并行开发代码契约与防冲突规范.md`
- 需求分析与评分点：`docs/01-需求分析说明书.md`
- 架构与目录结构：`docs/02-技术选型与架构设计.md`
- 客户端与服务端数据库：`docs/03-数据库设计说明书.md`
- 天气 API 与自建后端 API：`docs/04-API接口设计文档.md`
- UI 原型与交互：`docs/05-UI界面原型与交互设计.md`
- 测试用例与答辩指南：`docs/06-项目开发计划与测试方案.md`
