package com.skywhisper.weather.data.remote.dto.weather

import com.google.gson.annotations.SerializedName

/**
 * 和风旧版天气预警接口的响应。
 *
 * @property code 和风业务状态码，成功时为 "200"。
 * @property updateTime 和风最近更新时间，保留 ISO 8601 原文。
 * @property fxLink 和风对应数据页面的链接。
 * @property warning 天气预警列表，无预警时为空列表。
 * @property refer 数据来源与许可声明。
 */
data class WarningResponse(
    @field:SerializedName("code") val code: String? = null,
    @field:SerializedName("updateTime") val updateTime: String? = null,
    @field:SerializedName("fxLink") val fxLink: String? = null,
    @field:SerializedName("warning") val warning: List<WarningDto?>? = null,
    @field:SerializedName("refer") val refer: QWeatherReferDto? = null
)

/**
 * 和风发布的一条天气预警，保留发布时间、等级和正文。
 *
 * @property id 预警唯一标识。
 * @property sender 预警发布单位。
 * @property pubTime 预警发布时间，保留 ISO 8601 原文。
 * @property title 预警标题。
 * @property startTime 预警开始时间，保留 ISO 8601 原文。
 * @property endTime 预警结束时间，保留 ISO 8601 原文。
 * @property status 预警发布或更新状态。
 * @property level 旧版预警等级，已弃用且可能为空。
 * @property severity 预警严重程度编码。
 * @property severityColor 严重程度对应的颜色编码。
 * @property type 预警事件类型编码。
 * @property typeName 预警事件类型名称。
 * @property urgency 预警紧迫程度。
 * @property certainty 预警确定程度。
 * @property text 预警详细正文。
 * @property related 被本条预警更新的关联预警 ID。
 */
data class WarningDto(
    @field:SerializedName("id") val id: String? = null,
    @field:SerializedName("sender") val sender: String? = null,
    @field:SerializedName("pubTime") val pubTime: String? = null,
    @field:SerializedName("title") val title: String? = null,
    @field:SerializedName("startTime") val startTime: String? = null,
    @field:SerializedName("endTime") val endTime: String? = null,
    @field:SerializedName("status") val status: String? = null,
    @field:SerializedName("level") val level: String? = null,
    @field:SerializedName("severity") val severity: String? = null,
    @field:SerializedName("severityColor") val severityColor: String? = null,
    @field:SerializedName("type") val type: String? = null,
    @field:SerializedName("typeName") val typeName: String? = null,
    @field:SerializedName("urgency") val urgency: String? = null,
    @field:SerializedName("certainty") val certainty: String? = null,
    @field:SerializedName("text") val text: String? = null,
    @field:SerializedName("related") val related: String? = null
)
