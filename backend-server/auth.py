"""密码哈希与 JWT 鉴权工具。

- 密码使用 bcrypt 加盐哈希，数据库不保存明文；
- JWT 使用 HS256，subject 保存用户 ID，默认有效期 7 天（168 小时）；
- 提供“必须登录”和“可选登录”两种 FastAPI 依赖。
"""

from __future__ import annotations

from datetime import datetime, timedelta, timezone
from typing import Optional

import bcrypt
import jwt
from fastapi import Depends, HTTPException
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from sqlalchemy.orm import Session

from config import JWT_ALGORITHM, JWT_EXPIRE_HOURS, JWT_SECRET
from database import get_db
from models import User

# auto_error=False：未携带 Token 时返回 None，供“可选登录”的图片列表接口使用
bearer_scheme = HTTPBearer(auto_error=False)


def now_ms() -> int:
    """返回当前时间的 13 位毫秒时间戳。"""
    return int(datetime.now(tz=timezone.utc).timestamp() * 1000)


def hash_password(password: str) -> str:
    """使用 bcrypt 生成密码哈希。"""
    return bcrypt.hashpw(password.encode("utf-8"), bcrypt.gensalt()).decode("utf-8")


def verify_password(password: str, password_hash: str) -> bool:
    """校验明文密码与数据库中的 bcrypt 哈希是否匹配。"""
    try:
        return bcrypt.checkpw(password.encode("utf-8"), password_hash.encode("utf-8"))
    except (ValueError, TypeError):
        return False


def create_access_token(user_id: int) -> str:
    """签发 JWT Access Token。"""
    issued_at = datetime.now(tz=timezone.utc)
    payload = {
        "sub": str(user_id),
        "iat": issued_at,
        "exp": issued_at + timedelta(hours=JWT_EXPIRE_HOURS),
    }
    return jwt.encode(payload, JWT_SECRET, algorithm=JWT_ALGORITHM)


def decode_access_token(token: str) -> Optional[int]:
    """解析 JWT，返回用户 ID；无效或过期返回 None。"""
    try:
        payload = jwt.decode(token, JWT_SECRET, algorithms=[JWT_ALGORITHM])
        subject = payload.get("sub")
        return int(subject) if subject is not None else None
    except (jwt.PyJWTError, TypeError, ValueError):
        return None


def _resolve_user(
    credentials: Optional[HTTPAuthorizationCredentials],
    db: Session,
) -> Optional[User]:
    """从 Authorization 头解析当前用户，未登录或 Token 无效时返回 None。"""
    if credentials is None or not credentials.credentials:
        return None
    user_id = decode_access_token(credentials.credentials)
    if user_id is None:
        return None
    return db.get(User, user_id)


def get_optional_user(
    credentials: Optional[HTTPAuthorizationCredentials] = Depends(bearer_scheme),
    db: Session = Depends(get_db),
) -> Optional[User]:
    """可选登录依赖：游客可访问，携带有效 Token 时返回当前用户。"""
    return _resolve_user(credentials, db)


def get_current_user(
    credentials: Optional[HTTPAuthorizationCredentials] = Depends(bearer_scheme),
    db: Session = Depends(get_db),
) -> User:
    """必须登录依赖：Token 缺失、无效或过期时抛出 401。"""
    user = _resolve_user(credentials, db)
    if user is None:
        raise HTTPException(status_code=401, detail="未登录或登录已过期")
    return user
