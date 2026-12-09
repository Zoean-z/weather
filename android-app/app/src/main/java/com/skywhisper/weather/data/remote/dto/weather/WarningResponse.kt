package com.skywhisper.weather.data.remote.dto.weather

import com.google.gson.annotations.SerializedName

/**
 * 和风新版实时天气预警响应。
 *
 * @property metadata 响应元数据，包含无预警标记。
 * @property alerts 查询地点的预警消息列表。
 */
data class WarningResponse(
    @field:SerializedName("metadata") val metadata: WarningMetadataDto? = null,
    @field:SerializedName("alerts") val alerts: List<WarningDto?>? = null
)

/**
 * 和风预警接口的结果标记。
 *
 * @property zeroResult 请求成功但查询地点无预警时为 true。
 */
data class WarningMetadataDto(
    @field:SerializedName("zeroResult") val zeroResult: Boolean? = null
)

/**
 * 和风发布的一条预警消息。
 *
 * @property id 预警消息唯一标识。
 * @property headline 预警标题。
 * @property description 预警正文。
 * @property color 预警颜色。
 * @property eventType 预警事件类型。
 * @property messageType 发布、更新或撤销信息。
 */
data class WarningDto(
    @field:SerializedName("id") val id: String? = null,
    @field:SerializedName("headline") val headline: String? = null,
    @field:SerializedName("description") val description: String? = null,
    @field:SerializedName("color") val color: WarningColorDto? = null,
    @field:SerializedName("eventType") val eventType: WarningEventTypeDto? = null,
    @field:SerializedName("messageType") val messageType: WarningMessageTypeDto? = null
)

/**
 * 预警颜色，用于恢复领域模型中的文字等级。
 *
 * @property code 官方颜色编码，例如 blue。
 */
data class WarningColorDto(
    @field:SerializedName("code") val code: String? = null
)

/**
 * 预警对应的气象事件。
 *
 * @property name 事件名称，例如大风。
 */
data class WarningEventTypeDto(
    @field:SerializedName("name") val name: String? = null
)

/**
 * 预警更新或撤销的标识。
 *
 * @property code 消息性质，取值包括 alert、update 和 cancel。
 * @property supersedes 被此消息替代或撤销的预警 ID。
 */
data class WarningMessageTypeDto(
    @field:SerializedName("code") val code: String? = null,
    @field:SerializedName("supersedes") val supersedes: List<String>? = null
)
