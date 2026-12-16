"""服务端 ORM 数据表模型。

包含三张表：
- users：用户账号与 bcrypt 密码哈希；
- city_live_photos：城市实景图片；
- photo_likes：点赞关系（user_id + photo_id 唯一约束，从数据库层面防止重复点赞）。

所有 created_at 字段统一为 13 位毫秒时间戳（int）。
"""

from __future__ import annotations

from sqlalchemy import BigInteger, Column, ForeignKey, Index, Integer, String, Text, UniqueConstraint
from sqlalchemy.orm import relationship

from database import Base


class User(Base):
    """用户表。"""

    __tablename__ = "users"

    id = Column(Integer, primary_key=True, autoincrement=True)
    username = Column(String(20), unique=True, nullable=False, index=True)
    password_hash = Column(String(255), nullable=False)
    nickname = Column(String(50), nullable=False)
    created_at = Column(BigInteger, nullable=False)

    photos = relationship("CityLivePhoto", back_populates="author", cascade="all, delete-orphan")
    likes = relationship("PhotoLike", back_populates="user", cascade="all, delete-orphan")


class CityLivePhoto(Base):
    """城市实景图片表。"""

    __tablename__ = "city_live_photos"

    id = Column(Integer, primary_key=True, autoincrement=True)
    user_id = Column(Integer, ForeignKey("users.id", ondelete="CASCADE"), nullable=False)
    city_id = Column(String(20), nullable=False)
    city_name = Column(String(50), nullable=False)
    image_url = Column(String(255), nullable=False)
    description = Column(Text, nullable=False, default="")
    weather_tag = Column(String(20), nullable=False, default="")
    temp_snapshot = Column(String(20), nullable=False, default="")
    like_count = Column(Integer, nullable=False, default=0)
    created_at = Column(BigInteger, nullable=False)

    author = relationship("User", back_populates="photos")
    likes = relationship("PhotoLike", back_populates="photo", cascade="all, delete-orphan")

    __table_args__ = (
        # 加速“按城市查询最新实景图”的分页查询
        Index("idx_photos_city_created", "city_id", "created_at"),
    )


class PhotoLike(Base):
    """点赞关系表。"""

    __tablename__ = "photo_likes"

    id = Column(Integer, primary_key=True, autoincrement=True)
    user_id = Column(Integer, ForeignKey("users.id", ondelete="CASCADE"), nullable=False)
    photo_id = Column(Integer, ForeignKey("city_live_photos.id", ondelete="CASCADE"), nullable=False)
    created_at = Column(BigInteger, nullable=False)

    user = relationship("User", back_populates="likes")
    photo = relationship("CityLivePhoto", back_populates="likes")

    __table_args__ = (
        # 同一用户对同一张图片只能有一条点赞记录
        UniqueConstraint("user_id", "photo_id", name="uq_photo_like_user_photo"),
    )
