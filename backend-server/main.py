"""晴语天气后端服务入口。

启动方式（在 backend-server 目录下）：
    uvicorn main:app --host 0.0.0.0 --port 8000 --reload

Swagger 文档：http://localhost:8000/docs
"""

from __future__ import annotations

import logging

from fastapi import FastAPI, Request
from fastapi.exceptions import RequestValidationError
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import JSONResponse
from fastapi.staticfiles import StaticFiles
from starlette.exceptions import HTTPException as StarletteHTTPException

from config import UPLOAD_DIR, UPLOAD_URL_PREFIX
from database import Base, engine
from routers import ai_router, photo_router, user_router

logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s | %(levelname)s | %(name)s | %(message)s",
)

# 启动时自动建表（课程设计无需引入 Alembic 迁移）
Base.metadata.create_all(bind=engine)

app = FastAPI(
    title="晴语天气（SkyWhisper）后端服务",
    description=(
        "《移动应用开发》课程设计 —— 城市实景图片共享 + 大模型 AI 生活建议代理。\n\n"
        "统一响应格式：{code, message, data}；业务错误通过 body.code 返回，HTTP 状态保持 200，"
        "便于 Android Retrofit 端统一处理。"
    ),
    version="1.0.0",
)

# 课程演示阶段允许局域网内任意来源访问（Android 模拟器 / 真机 / Swagger）
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=False,
    allow_methods=["*"],
    allow_headers=["*"],
)

# 静态映射实景图片目录：/uploads/xxx.jpg
app.mount(UPLOAD_URL_PREFIX, StaticFiles(directory=str(UPLOAD_DIR)), name="uploads")

app.include_router(user_router.router, prefix="/api/v1")
app.include_router(photo_router.router, prefix="/api/v1")
app.include_router(ai_router.router, prefix="/api/v1")


@app.get("/api/v1/health", tags=["系统"], summary="健康检查")
def health_check() -> dict:
    """用于确认后端是否已正常启动。"""
    return {"code": 200, "message": "success", "data": {"status": "ok"}}


@app.exception_handler(StarletteHTTPException)
async def handle_http_exception(request: Request, exc: StarletteHTTPException) -> JSONResponse:
    """把 /api/v1 下的 HTTPException 统一包装为业务响应结构。

    静态资源 /uploads 的 404 必须保留真实 HTTP 状态，否则 Coil 等图片加载库
    会把“图片不存在”误判为加载成功。
    """
    if request.url.path.startswith("/api/v1"):
        return JSONResponse(
            status_code=200,
            content={"code": exc.status_code, "message": str(exc.detail), "data": None},
        )
    return JSONResponse(
        status_code=exc.status_code,
        content={"detail": str(exc.detail)},
    )


@app.exception_handler(RequestValidationError)
async def handle_validation_error(request: Request, exc: RequestValidationError) -> JSONResponse:
    """参数校验失败时返回 400，避免 Android 端直接收到 FastAPI 默认的 422 结构。"""
    errors = exc.errors()
    message = errors[0].get("msg", "参数校验失败") if errors else "参数校验失败"
    return JSONResponse(
        status_code=200,
        content={"code": 400, "message": str(message), "data": None},
    )


@app.exception_handler(Exception)
async def handle_unexpected_error(request: Request, exc: Exception) -> JSONResponse:
    """兜底异常处理：记录日志，避免把堆栈直接暴露给客户端。"""
    logging.exception("服务器内部错误: %s", exc)
    if request.url.path.startswith("/api/v1"):
        return JSONResponse(
            status_code=200,
            content={"code": 500, "message": "服务器内部错误，请稍后重试", "data": None},
        )
    return JSONResponse(status_code=500, content={"detail": "服务器内部错误"})
