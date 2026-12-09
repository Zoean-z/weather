# SkyWhisper 后端服务（成员 C 专属目录）

> **开始编码前请务必阅读根目录 [AGENTS.md](../AGENTS.md) 与 [docs/07-并行开发代码契约与防冲突规范.md](../docs/07-并行开发代码契约与防冲突规范.md)**。

## 职责清单
1. 基于 **Python FastAPI + SQLAlchemy (SQLite)** 实现 [docs/04-API接口设计文档.md](../docs/04-API接口设计文档.md) 中的全部自建后端接口：
   - `POST /api/v1/auth/register`、`POST /api/v1/auth/login`（JWT 鉴权）
   - `POST /api/v1/photos/upload`（Multipart 实景图上传，校验格式与 ≤5MB，存入 `./uploads/` 并静态映射 `/uploads`）
   - `GET /api/v1/photos`（按 `city_id` 分页倒序查询）
   - `POST /api/v1/photos/{photo_id}/like`（防重复点赞）
   - `DELETE /api/v1/photos/{photo_id}`（仅允许作者删除）
   - `POST /api/v1/ai/advice`（调用 OpenAI 兼容大模型 API 生成结构化 JSON 生活建议，超时或失败自动降级本地规则引擎）
2. 所有返回的 `created_at` 时间戳**统一为 13 位毫秒（int）**。
3. 复制 `.env.example` 为 `.env` 填入本地密钥，切勿提交 `.env`。
