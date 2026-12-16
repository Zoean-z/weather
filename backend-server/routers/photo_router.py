"""城市实景图片共享路由。

包含：
- 上传实景图（Multipart，校验格式与 5MB 上限，压缩后落盘）；
- 按城市分页倒序查询（游客可看，登录后返回 is_liked）；
- 点赞/取消点赞（数据库唯一约束防重复）；
- 删除自己发布的图片。

接口契约见 docs/04-API接口设计文档.md 第二部分 2.3 节。
"""

from __future__ import annotations

import io
import uuid
from datetime import datetime
from pathlib import Path
from typing import Optional

from fastapi import APIRouter, Depends, File, Form, HTTPException, Query, UploadFile
from PIL import Image, ImageOps
from sqlalchemy import func, select, update
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session, joinedload

from auth import get_current_user, get_optional_user, now_ms
from config import ALLOWED_IMAGE_EXTENSIONS, MAX_UPLOAD_SIZE, UPLOAD_DIR, UPLOAD_URL_PREFIX
from database import get_db
from models import CityLivePhoto, PhotoLike, User
from schemas import ApiResponse, LikeData, PhotoData, PhotoPageData

router = APIRouter(prefix="/photos", tags=["城市实景图片"])

# 限制 Pillow 可解码的最大像素，防止超大图片导致内存占用过高
Image.MAX_IMAGE_PIXELS = 50_000_000


def _photo_to_data(photo: CityLivePhoto, is_liked: bool) -> PhotoData:
    """把 ORM 图片对象转换为客户端 DTO 数据。"""
    return PhotoData(
        id=photo.id,
        city_id=photo.city_id,
        city_name=photo.city_name,
        image_url=photo.image_url,
        description=photo.description or "",
        weather_tag=photo.weather_tag or "",
        temp_snapshot=photo.temp_snapshot or "",
        author_id=photo.user_id,
        author_nickname=photo.author.nickname if photo.author else "",
        like_count=photo.like_count,
        is_liked=is_liked,
        created_at=photo.created_at,
    )


def _save_upload_image(file: UploadFile) -> str:
    """校验并保存上传图片，返回形如 /uploads/xxx.jpg 的相对访问路径。"""
    filename = file.filename or ""
    suffix = Path(filename).suffix.lower()
    if suffix not in ALLOWED_IMAGE_EXTENSIONS:
        raise HTTPException(status_code=400, detail="仅支持 jpg、jpeg、png、webp 格式的图片")

    if file.content_type and not file.content_type.startswith("image/"):
        raise HTTPException(status_code=400, detail="上传文件不是有效的图片类型")

    # 多读取 1 字节用于判断是否超过上限
    raw = file.file.read(MAX_UPLOAD_SIZE + 1)
    if not raw:
        raise HTTPException(status_code=400, detail="上传图片不能为空")
    if len(raw) > MAX_UPLOAD_SIZE:
        raise HTTPException(status_code=400, detail="图片大小不能超过 5MB")

    # 先用 Pillow 验证图片真实可解码，避免只改扩展名的伪造文件
    try:
        with Image.open(io.BytesIO(raw)) as probe:
            probe.verify()
    except Exception:
        raise HTTPException(status_code=400, detail="图片文件已损坏或格式不受支持")

    # 重新打开并统一转 JPEG：顺带修正 EXIF 方向、限制长边、降低存储体积
    try:
        with Image.open(io.BytesIO(raw)) as image:
            image = ImageOps.exif_transpose(image)
            if image.mode in ("RGBA", "LA", "P"):
                rgba = image.convert("RGBA")
                background = Image.new("RGB", rgba.size, (255, 255, 255))
                background.paste(rgba, mask=rgba.split()[-1])
                image = background
            elif image.mode != "RGB":
                image = image.convert("RGB")

            image.thumbnail((1920, 1920), Image.LANCZOS)

            stored_name = f"{datetime.now().strftime('%Y%m%d')}_{uuid.uuid4().hex[:8]}.jpg"
            target = UPLOAD_DIR / stored_name
            image.save(target, format="JPEG", quality=88, optimize=True)
    except HTTPException:
        raise
    except Exception:
        raise HTTPException(status_code=500, detail="图片处理失败，请稍后重试")

    return f"{UPLOAD_URL_PREFIX}/{stored_name}"


@router.post("/upload", response_model=ApiResponse[PhotoData], summary="上传城市实景图片")
def upload_photo(
    file: UploadFile = File(..., description="图片文件，jpg/jpeg/png/webp，最大 5MB"),
    city_id: str = Form(..., description="城市 ID，如 101010100"),
    city_name: str = Form(..., description="城市名称，如 北京"),
    description: str = Form("", description="实景描述，最多 140 字"),
    weather_tag: str = Form("", description="天气标签，如 晴、小雨"),
    temp_snapshot: str = Form("", description="拍摄时温度，如 6℃"),
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> ApiResponse[PhotoData]:
    """登录用户上传实景图片，服务端会再次压缩并保存到本地 uploads 目录。"""
    city_id = city_id.strip()
    city_name = city_name.strip()
    if not city_id or not city_name:
        raise HTTPException(status_code=400, detail="城市 ID 与城市名称不能为空")
    if len(description) > 140:
        raise HTTPException(status_code=400, detail="实景描述不能超过 140 字")

    image_url = _save_upload_image(file)
    stored_path = UPLOAD_DIR / Path(image_url).name

    photo = CityLivePhoto(
        user_id=current_user.id,
        city_id=city_id,
        city_name=city_name,
        image_url=image_url,
        description=description.strip(),
        weather_tag=weather_tag.strip(),
        temp_snapshot=temp_snapshot.strip(),
        like_count=0,
        created_at=now_ms(),
    )
    db.add(photo)
    try:
        db.commit()
        db.refresh(photo)
    except Exception:
        db.rollback()
        # 数据库写入失败时清理已落盘的图片，避免产生孤儿文件
        stored_path.unlink(missing_ok=True)
        raise HTTPException(status_code=500, detail="图片保存失败，请稍后重试")

    return ApiResponse(message="上传成功", data=_photo_to_data(photo, is_liked=False))


@router.get("", response_model=ApiResponse[PhotoPageData], summary="分页查询城市实景图片")
def list_photos(
    city_id: str = Query(..., description="目标城市 ID"),
    page: int = Query(1, ge=1, description="页码，从 1 开始"),
    page_size: int = Query(20, ge=1, le=50, description="每页数量，最大 50"),
    current_user: Optional[User] = Depends(get_optional_user),
    db: Session = Depends(get_db),
) -> ApiResponse[PhotoPageData]:
    """按发布时间倒序分页返回指定城市的实景图片；携带 Token 时同时返回 is_liked。"""
    city_id = city_id.strip()
    if not city_id:
        raise HTTPException(status_code=400, detail="city_id 不能为空")

    total = db.scalar(
        select(func.count()).select_from(CityLivePhoto).where(CityLivePhoto.city_id == city_id)
    ) or 0

    stmt = (
        select(CityLivePhoto)
        .options(joinedload(CityLivePhoto.author))
        .where(CityLivePhoto.city_id == city_id)
        .order_by(CityLivePhoto.created_at.desc(), CityLivePhoto.id.desc())
        .offset((page - 1) * page_size)
        .limit(page_size)
    )
    photos = db.scalars(stmt).unique().all()

    liked_ids: set[int] = set()
    if current_user is not None and photos:
        photo_ids = [photo.id for photo in photos]
        liked_ids = set(
            db.scalars(
                select(PhotoLike.photo_id).where(
                    PhotoLike.user_id == current_user.id,
                    PhotoLike.photo_id.in_(photo_ids),
                )
            ).all()
        )

    items = [_photo_to_data(photo, photo.id in liked_ids) for photo in photos]
    return ApiResponse(
        data=PhotoPageData(total=total, page=page, page_size=page_size, items=items)
    )


@router.post("/{photo_id}/like", response_model=ApiResponse[LikeData], summary="点赞/取消点赞")
def toggle_like(
    photo_id: int,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> ApiResponse[LikeData]:
    """点赞与取消点赞共用同一接口；通过唯一约束保证同一用户不会重复点赞。"""
    photo = db.get(CityLivePhoto, photo_id)
    if photo is None:
        raise HTTPException(status_code=404, detail="实景图片不存在")

    like = db.scalar(
        select(PhotoLike).where(
            PhotoLike.user_id == current_user.id,
            PhotoLike.photo_id == photo_id,
        )
    )

    if like is not None:
        # 已点赞 -> 取消点赞，计数减一且不低于 0
        db.delete(like)
        db.execute(
            update(CityLivePhoto)
            .where(CityLivePhoto.id == photo_id)
            .values(like_count=func.max(0, CityLivePhoto.like_count - 1))
        )
        is_liked = False
    else:
        # 未点赞 -> 新增点赞，计数加一
        db.add(
            PhotoLike(
                user_id=current_user.id,
                photo_id=photo_id,
                created_at=now_ms(),
            )
        )
        db.execute(
            update(CityLivePhoto)
            .where(CityLivePhoto.id == photo_id)
            .values(like_count=CityLivePhoto.like_count + 1)
        )
        is_liked = True

    try:
        db.commit()
    except IntegrityError:
        # 并发重复点赞时回滚，并以数据库中的最终状态为准
        db.rollback()
        like = db.scalar(
            select(PhotoLike).where(
                PhotoLike.user_id == current_user.id,
                PhotoLike.photo_id == photo_id,
            )
        )
        is_liked = like is not None

    db.refresh(photo)
    return ApiResponse(
        message="ok",
        data=LikeData(photo_id=photo.id, is_liked=is_liked, like_count=photo.like_count),
    )


@router.delete("/{photo_id}", response_model=ApiResponse[dict], summary="删除自己的实景图片")
def delete_photo(
    photo_id: int,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> ApiResponse[dict]:
    """仅允许发布者删除自己的图片，同时清理点赞记录与磁盘文件。"""
    photo = db.get(CityLivePhoto, photo_id)
    if photo is None:
        raise HTTPException(status_code=404, detail="实景图片不存在")
    if photo.user_id != current_user.id:
        raise HTTPException(status_code=403, detail="无权删除他人发布的实景图片")

    stored_path = UPLOAD_DIR / Path(photo.image_url).name

    db.delete(photo)
    db.commit()

    # 数据库删除成功后再删文件；文件不存在时忽略，保证接口幂等
    try:
        stored_path.unlink(missing_ok=True)
    except OSError:
        pass

    return ApiResponse(message="删除成功", data=None)
