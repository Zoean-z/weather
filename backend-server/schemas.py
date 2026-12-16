"""Pydantic 请求/响应模型。

所有接口统一返回 {code, message, data} 结构，Android 端只需判断 body.code。
"""

from __future__ import annotations

from typing import Generic, List, Optional, TypeVar

from pydantic import BaseModel, Field

T = TypeVar("T")


class ApiResponse(BaseModel, Generic[T]):
    """统一响应外壳。"""

    code: int = 200
    message: str = "success"
    data: Optional[T] = None


# ---------------- 用户认证 ----------------

class RegisterRequest(BaseModel):
    """注册请求。"""

    username: str = Field(..., min_length=3, max_length=20, pattern=r"^[A-Za-z0-9_]+$")
    password: str = Field(..., min_length=6, max_length=64)
    nickname: str = Field(..., min_length=1, max_length=20)


class LoginRequest(BaseModel):
    """登录请求。"""

    username: str = Field(..., min_length=1, max_length=20)
    password: str = Field(..., min_length=1, max_length=64)


class AuthData(BaseModel):
    """登录/注册成功后的用户数据。"""

    user_id: int
    username: str
    nickname: str
    access_token: str


# ---------------- 城市实景图片 ----------------

class PhotoData(BaseModel):
    """单张实景图片的返回结构。"""

    id: int
    city_id: str
    city_name: str
    image_url: str
    description: str = ""
    weather_tag: str = ""
    temp_snapshot: str = ""
    author_id: int
    author_nickname: str
    like_count: int
    is_liked: bool
    created_at: int


class PhotoPageData(BaseModel):
    """实景图片分页结果。"""

    total: int
    page: int
    page_size: int
    items: List[PhotoData]


class LikeData(BaseModel):
    """点赞/取消点赞结果。"""

    photo_id: int
    is_liked: bool
    like_count: int


# ---------------- 大模型生活建议 ----------------

class AiAdviceRequest(BaseModel):
    """AI 生活建议请求，字段与 docs/04-API接口设计文档.md 保持一致。"""

    city_name: str = ""
    temp: str = ""
    feels_like: str = ""
    weather_text: str = ""
    humidity: str = ""
    wind_dir: str = ""
    wind_scale: str = ""
    aqi_category: Optional[str] = None
    today_max: str = ""
    today_min: str = ""
    tomorrow_summary: str = ""
    preference: str = "默认通用"


class AiAdviceData(BaseModel):
    """AI 生活建议返回结构。"""

    dressing: str
    travel: str
    sport: str
    summary: str
    model_name: str
    is_fallback: bool
