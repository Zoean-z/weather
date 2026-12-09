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

---

## 本地启动

```powershell
cd backend-server
python -m venv .venv
.\.venv\Scripts\activate
pip install -r requirements.txt

# 首次运行复制配置模板，并填写 JWT_SECRET / LLM_API_KEY
Copy-Item .env.example .env

# 启动服务（局域网真机联调必须绑定 0.0.0.0）
uvicorn main:app --host 0.0.0.0 --port 8000 --reload
```

- Swagger 文档：<http://localhost:8000/docs>
- 健康检查：<http://localhost:8000/api/v1/health>
- 上传图片静态访问：`http://localhost:8000/uploads/xxx.jpg`

> 未配置 `LLM_API_KEY` 或大模型超时/额度不足时，`/api/v1/ai/advice` 会自动返回本地规则引擎结果：
> `model_name = "local_rule_engine"`、`is_fallback = true`，客户端展示逻辑无需改变。

---

## 统一响应约定

- 业务接口统一返回 `{ "code": 200, "message": "success", "data": ... }`；
- 业务错误（用户名已存在、未登录、无权限等）同样返回 HTTP 200，由 `body.code` 表示真实状态，便于 Android Retrofit 端统一处理；
- `/uploads/**` 静态资源保留真实 HTTP 状态码（图片不存在时返回 404，避免 Coil 误判）。

---

## Android 端联调装配（由成员 A 在 AppContainer 中完成）

> C 不修改 `di/AppContainer.kt`，以下代码片段供 A 合入时参考。

```kotlin
private val backendApi by lazy {
    BackendApiFactory.create(BuildConfig.BACKEND_BASE_URL)
}

private val tokenDataStore by lazy {
    TokenDataStore(appContext)
}

val authRepository: AuthRepository by lazy {
    AuthRepositoryImpl(backendApi, tokenDataStore)
}

val photoRepository: PhotoRepository by lazy {
    PhotoRepositoryImpl(appContext, backendApi)
}

val aiAdviceRepository: AiAdviceRepository by lazy {
    // 使用成员 B 已合入的 Room AiAdviceDao 缓存，与 AppContainer 的 TODO 完全一致
    AiAdviceRepositoryImpl(backendApi, database.aiAdviceDao())
}
```

联调注意：

1. 模拟器访问本机后端使用 `http://10.0.2.2:8000`；真机改为电脑局域网 IP，并放行 Windows 防火墙 8000 端口。
2. `BACKEND_BASE_URL` 只需填服务根地址，`BackendApiFactory` 会自动补 `/api/v1/`。
3. 实景图片 URL 由 `PhotoRepositoryImpl` 统一拼接，UI 直接使用 `LivePhoto.imageUrl` 即可。
4. C 已提供 `RoomAiAdviceCache` 适配器，联调时直接使用 `database.aiAdviceDao()`；`PrefsAiAdviceCache` 仅作为脱离 Room 的独立调试兜底。
