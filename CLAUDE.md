# Claude Code 项目协作规范

请严格遵守根目录 [AGENTS.md](./AGENTS.md) 与 [docs/07-并行开发代码契约与防冲突规范.md](./docs/07-并行开发代码契约与防冲突规范.md) 中的全部规则。

核心速记：
1. 动手前先确认当前协助的是成员 A / B / C 哪一位，只在对应目录内开发，禁止越界修改他人文件或共享入口（`build.gradle.kts`、`MainActivity.kt`、`AppContainer.kt`、`ui/**` 等仅归成员 A）。
2. `model/**` 与 `data/repository/*Repository.kt` 为冻结契约，严禁私自改名或增删字段。
3. 全系统时间戳统一为 13 位毫秒（ms）；图片路径由客户端 Repository 层统一拼接 `BuildConfig.BACKEND_BASE_URL`。
4. 所有类、公开方法、核心逻辑必须编写中文注释（课程设计硬性考核要求）。
