"""用户认证路由：注册、登录。

接口契约见 docs/04-API接口设计文档.md 第二部分 2.2 节。
"""

from __future__ import annotations

from fastapi import APIRouter, Depends, HTTPException
from sqlalchemy import select
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from auth import create_access_token, hash_password, now_ms, verify_password
from database import get_db
from models import User
from schemas import ApiResponse, AuthData, LoginRequest, RegisterRequest

router = APIRouter(prefix="/auth", tags=["用户认证"])


def _build_auth_data(user: User) -> AuthData:
    """把 ORM 用户对象转换为登录/注册响应数据。"""
    return AuthData(
        user_id=user.id,
        username=user.username,
        nickname=user.nickname,
        access_token=create_access_token(user.id),
    )


@router.post("/register", response_model=ApiResponse[AuthData], summary="用户注册")
def register(payload: RegisterRequest, db: Session = Depends(get_db)) -> ApiResponse[AuthData]:
    """注册新用户，成功后直接签发 JWT，实现“注册即登录”。"""
    username = payload.username.strip()
    nickname = payload.nickname.strip()

    existing = db.scalar(select(User).where(User.username == username))
    if existing is not None:
        raise HTTPException(status_code=400, detail="用户名已存在")

    user = User(
        username=username,
        password_hash=hash_password(payload.password),
        nickname=nickname or username,
        created_at=now_ms(),
    )
    db.add(user)
    try:
        db.commit()
    except IntegrityError:
        # 处理并发注册同一用户名的极端情况
        db.rollback()
        raise HTTPException(status_code=400, detail="用户名已存在")
    db.refresh(user)

    return ApiResponse(message="注册成功", data=_build_auth_data(user))


@router.post("/login", response_model=ApiResponse[AuthData], summary="用户登录")
def login(payload: LoginRequest, db: Session = Depends(get_db)) -> ApiResponse[AuthData]:
    """校验用户名与密码，成功后签发 JWT。"""
    user = db.scalar(select(User).where(User.username == payload.username.strip()))
    if user is None or not verify_password(payload.password, user.password_hash):
        # 不区分“用户不存在”和“密码错误”，避免账号枚举
        raise HTTPException(status_code=400, detail="用户名或密码错误")

    return ApiResponse(message="登录成功", data=_build_auth_data(user))
