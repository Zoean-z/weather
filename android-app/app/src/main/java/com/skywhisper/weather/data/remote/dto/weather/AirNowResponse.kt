package com.skywhisper.weather.data.remote.dto.weather

import com.google.gson.annotations.SerializedName

/**
 * 和风新版实时空气质量响应。
 *
 * @property indexes 查询地点适用的空气质量指数列表。
 */
data class AirNowResponse(
    @field:SerializedName("indexes") val indexes: List<AirQualityIndexDto?>? = null
)

/**
 * 一种标准下的空气质量指数和等级。
 *
 * @property code 指数标准编码，例如中国标准 cn-mee。
 * @property aqi 空气质量指数数值。
 * @property category 空气质量类别，例如优或良。
 */
data class AirQualityIndexDto(
    @field:SerializedName("code") val code: String? = null,
    @field:SerializedName("aqi") val aqi: Double? = null,
    @field:SerializedName("category") val category: String? = null
)
