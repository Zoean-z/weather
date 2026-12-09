"""大模型智能生活建议路由。

优先调用 OpenAI 兼容大模型（DeepSeek / 通义千问等）；
当未配置 Key、超时、额度不足或返回内容无法解析时，自动降级到本地规则引擎，
保证客户端在任何情况下都能拿到结构稳定的生活建议。
"""

from __future__ import annotations

import json
import logging
import re
from typing import Any

import httpx
from fastapi import APIRouter

from config import LLM_API_KEY, LLM_BASE_URL, LLM_MODEL, LLM_TIMEOUT_SECONDS
from schemas import AiAdviceData, AiAdviceRequest, ApiResponse

logger = logging.getLogger(__name__)

router = APIRouter(prefix="/ai", tags=["AI 生活建议"])

SYSTEM_PROMPT = """你是一位专业、亲切的气象生活助手。请根据用户提供的实时天气、温差、风力、湿度、空气质量及个人偏好，给出实用、简明、有温度的生活建议。
要求：
1. 必须严格返回合法的 JSON 对象，不要包含任何 Markdown 代码块标记或多余解释。
2. JSON 字段固定为：dressing（穿衣建议，40~70字）、travel（出行建议，30~60字）、sport（运动建议，30~60字）、summary（一句话贴心提示，20字以内）。
3. 建议必须与输入的温度、风力、湿度、空气质量等数据逻辑一致。"""


def _parse_json_object(content: str) -> dict[str, Any]:
    """从大模型返回文本中提取 JSON 对象，兼容 ```json 代码块包裹的情况。"""
    text = (content or "").strip()
    text = re.sub(r"^```(?:json)?\s*", "", text, flags=re.IGNORECASE)
    text = re.sub(r"\s*```$", "", text)

    start = text.find("{")
    end = text.rfind("}")
    if start == -1 or end == -1 or end <= start:
        raise ValueError("大模型返回内容中未找到 JSON 对象")

    parsed = json.loads(text[start : end + 1])
    if not isinstance(parsed, dict):
        raise ValueError("大模型返回内容不是 JSON 对象")
    return parsed


def _build_user_prompt(payload: AiAdviceRequest) -> str:
    """把结构化天气数据拼接为大模型可读的中文提示词。"""
    return (
        f"城市：{payload.city_name or '未知城市'}\n"
        f"实时温度：{payload.temp}℃\n"
        f"体感温度：{payload.feels_like}℃\n"
        f"天气现象：{payload.weather_text or '未知'}\n"
        f"相对湿度：{payload.humidity}%\n"
        f"风向风力：{payload.wind_dir or '未知'} {payload.wind_scale}级\n"
        f"空气质量：{payload.aqi_category or '未知'}\n"
        f"今日温度范围：{payload.today_min}℃ ~ {payload.today_max}℃\n"
        f"明日天气摘要：{payload.tomorrow_summary or '暂无数据'}\n"
        f"用户偏好：{payload.preference or '默认通用'}\n"
        "请根据以上信息生成穿衣、出行、运动建议和一句话贴心提示，严格按 JSON 返回。"
    )


async def _call_llm(payload: AiAdviceRequest) -> AiAdviceData:
    """调用 OpenAI 兼容 Chat Completions 接口并校验返回字段。"""
    if not LLM_API_KEY:
        raise RuntimeError("未配置 LLM_API_KEY")

    request_body = {
        "model": LLM_MODEL,
        "messages": [
            {"role": "system", "content": SYSTEM_PROMPT},
            {"role": "user", "content": _build_user_prompt(payload)},
        ],
        "temperature": 0.7,
        "max_tokens": 800,
    }

    async with httpx.AsyncClient(timeout=LLM_TIMEOUT_SECONDS) as client:
        response = await client.post(
            f"{LLM_BASE_URL}/chat/completions",
            headers={
                "Authorization": f"Bearer {LLM_API_KEY}",
                "Content-Type": "application/json",
            },
            json=request_body,
        )
        response.raise_for_status()
        data = response.json()

    content = data["choices"][0]["message"]["content"]
    parsed = _parse_json_object(content)

    dressing = str(parsed.get("dressing", "")).strip()
    travel = str(parsed.get("travel", "")).strip()
    sport = str(parsed.get("sport", "")).strip()
    summary = str(parsed.get("summary", "")).strip()
    if not all((dressing, travel, sport, summary)):
        raise ValueError("大模型返回的 JSON 字段不完整")

    return AiAdviceData(
        dressing=dressing,
        travel=travel,
        sport=sport,
        summary=summary,
        model_name=LLM_MODEL,
        is_fallback=False,
    )


def _safe_int(value: str, default: int) -> int:
    """从可能包含单位（℃、级、%）的字符串中提取整数。"""
    try:
        cleaned = re.sub(r"[^\d\-]", "", value or "")
        if cleaned in ("", "-"):
            return default
        return int(cleaned)
    except (TypeError, ValueError):
        return default


def _build_fallback_advice(payload: AiAdviceRequest) -> AiAdviceData:
    """本地气象规则引擎：大模型不可用时仍返回完整、合理的四段式建议。"""
    city = payload.city_name.strip() or "当前城市"
    weather = payload.weather_text.strip() or "未知天气"
    temp = _safe_int(payload.temp, 20)
    feels_like = _safe_int(payload.feels_like, temp)
    humidity = _safe_int(payload.humidity, 50)
    wind_scale = _safe_int(payload.wind_scale, 2)
    aqi_category = (payload.aqi_category or "未知").strip()

    has_rain = any(word in weather for word in ("雨", "雷"))
    has_snow = "雪" in weather
    bad_air = aqi_category in ("中度污染", "重度污染", "严重污染")

    # 穿衣建议
    if temp <= 0:
        dressing = (
            f"{city}当前{temp}℃，体感{feels_like}℃，天气寒冷，"
            "建议穿厚羽绒服、加绒裤和保暖鞋，外出戴好帽子与围巾。"
        )
    elif temp <= 10:
        dressing = (
            f"当前{temp}℃，体感{feels_like}℃，建议穿羽绒服或厚外套，"
            "内搭毛衣或卫衣，早晚注意颈部保暖。"
        )
    elif temp <= 18:
        dressing = (
            f"当前{temp}℃，建议穿卫衣或针织衫搭配薄外套，"
            "采用洋葱式穿搭，方便根据室内外温差增减衣物。"
        )
    elif temp <= 26:
        dressing = (
            f"当前{temp}℃，体感舒适，建议长袖衬衫或薄T恤搭配轻便外套，"
            "早晚适当添衣。"
        )
    else:
        dressing = (
            f"当前{temp}℃，天气偏热，建议穿透气短袖和轻薄长裤，"
            "外出注意防晒并及时补水。"
        )
    if wind_scale >= 4:
        dressing += " 风力较大，建议选择防风外套。"
    if humidity >= 80:
        dressing += " 湿度较高，优先选择透气速干面料。"

    # 出行建议
    if has_snow:
        travel = "有降雪，路面可能湿滑，建议减少骑行，优先选择公共交通并穿防滑鞋。"
    elif has_rain:
        travel = "有降水，出门请携带雨具，骑行注意路面湿滑，通勤预留额外时间。"
    elif wind_scale >= 5:
        travel = "风力较大，骑行和步行请注意侧风，尽量避开高空悬挂物。"
    elif bad_air:
        travel = "空气质量一般，建议缩短户外停留时间，敏感人群外出佩戴口罩。"
    else:
        travel = "天气条件较好，适合步行或公共交通出行，注意根据温差增减衣物。"

    # 运动建议
    if has_rain or has_snow:
        sport = "有降水，建议改为室内运动，如瑜伽、跳绳或健身房训练。"
    elif bad_air:
        sport = "空气质量不佳，建议减少户外运动，可选择室内拉伸或轻量力量训练。"
    elif temp <= 0 or temp >= 32:
        sport = "气温不适宜户外剧烈运动，建议选择室内运动并充分热身。"
    else:
        sport = "天气适宜，推荐午后进行30分钟慢跑或快走，运动前充分热身，及时补水。"

    # 一句话总结
    if has_snow:
        tip = "雪天路滑，注意保暖和出行安全"
    elif has_rain:
        tip = "有雨记得带伞，通勤路上慢一点"
    elif wind_scale >= 5:
        tip = "风大注意防风，骑行多加小心"
    elif temp <= 5:
        tip = "天气寒冷，注意防寒保暖"
    elif temp >= 30:
        tip = "天气炎热，注意防晒补水"
    else:
        tip = "天气不错，保持好心情"
    summary = f"{city}{weather}{temp}℃，{tip}"

    return AiAdviceData(
        dressing=dressing,
        travel=travel,
        sport=sport,
        summary=summary,
        model_name="local_rule_engine",
        is_fallback=True,
    )


@router.post("/advice", response_model=ApiResponse[AiAdviceData], summary="生成智能生活建议")
async def get_advice(payload: AiAdviceRequest) -> ApiResponse[AiAdviceData]:
    """优先调用大模型；任何异常都自动降级到本地规则引擎，保证演示零失败。"""
    try:
        advice = await _call_llm(payload)
        return ApiResponse(message="success", data=advice)
    except Exception as exc:  # noqa: BLE001 - 故意兜底所有异常，保证接口永远可用
        logger.warning("调用大模型失败，已降级到本地规则引擎: %s", exc)
        return ApiResponse(message="success", data=_build_fallback_advice(payload))
