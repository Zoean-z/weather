# 成员 B 专属目录：`data/local`（Room SQLite 离线数据库）

请在此目录实现：
- `AppDatabase.kt`（Room 数据库，数据库名 `skywhisper_local.db`）
- `entity/`（5 张实体表：见 `docs/03-数据库设计说明书.md`，配置外键 `ON DELETE CASCADE`）
- `dao/`（`CityDao`、`WeatherDao`、`AiAdviceDao`，使用 `@Transaction` 原子覆盖预报缓存）
