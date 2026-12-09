"""晴语天气后端服务全局配置。

配置统一从 backend-server/.env 读取；未配置时使用适合本地课程演示的默认值。
真实密钥严禁提交到 Git，仓库仅保留 .env.example 模板。
"""

from __future__ import annotations

import os
from pathlib import Path

from dotenv import load_dotenv

# backend-server 目录绝对路径，保证无论从哪个工作目录启动 uvicorn 都能找到数据库和上传目录
BASE_DIR = Path(__file__).resolve().parent
load_dotenv(BASE_DIR / ".env")


def _normalize_database_url(raw: str) -> str:
    """把相对 SQLite 路径转换为基于 backend-server 目录的绝对路径。

    这样从仓库根目录或 backend-server 目录启动服务时，都会使用同一个数据库文件，
    避免出现“两个 skywhisper_server.db”导致数据对不上的问题。
    """
    prefix = "sqlite:///./"
    if raw.startswith(prefix):
        db_path = BASE_DIR / raw[len(prefix):]
        return f"sqlite:///{db_path.as_posix()}"
    return raw


# ---------------- JWT 鉴权配置 ----------------
JWT_SECRET: str = os.getenv("JWT_SECRET", "skywhisper_dev_secret_change_me")
JWT_ALGORITHM: str = "HS256"
JWT_EXPIRE_HOURS: int = int(os.getenv("JWT_EXPIRE_HOURS", "168"))

# ---------------- OpenAI 兼容大模型配置 ----------------
LLM_BASE_URL: str = os.getenv("LLM_BASE_URL", "https://api.deepseek.com/v1").rstrip("/")
_raw_llm_key: str = os.getenv("LLM_API_KEY", "").strip()
# 兼容直接复制 .env.example 后忘记替换占位符的情况，此时直接走本地规则引擎，避免白等超时
LLM_API_KEY: str = "" if _raw_llm_key.lower() in {
    "your_llm_api_key_here",
    "change_me",
    "sk-xxx",
} else _raw_llm_key
LLM_MODEL: str = os.getenv("LLM_MODEL", "deepseek-chat")
LLM_TIMEOUT_SECONDS: float = float(os.getenv("LLM_TIMEOUT_SECONDS", "12"))

# ---------------- 数据库与文件存储 ----------------
DATABASE_URL: str = _normalize_database_url(
    os.getenv("DATABASE_URL", "sqlite:///./skywhisper_server.db")
)
UPLOAD_DIR: Path = BASE_DIR / "uploads"
UPLOAD_DIR.mkdir(parents=True, exist_ok=True)
UPLOAD_URL_PREFIX: str = "/uploads"
MAX_UPLOAD_SIZE: int = 5 * 1024 * 1024
ALLOWED_IMAGE_EXTENSIONS: set[str] = {".jpg", ".jpeg", ".png", ".webp"}
