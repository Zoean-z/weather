package com.skywhisper.weather.data.remote.dto.backend

import com.google.gson.annotations.SerializedName

/**
 * AI 生活建议请求 DTO，字段与后端 /api/v1/ai/advice 保持一致。
 */
data class AiAdviceRequestDto(
    @SerializedName("city_name")
    val cityName: String,
    val temp: String,
    @SerializedName("feels_like")
    val feelsLike: String,
    @SerializedName("weather_text")
    val weatherText: String,
    val humidity: String,
    @SerializedName("wind_dir")
    val windDir: String,
    @SerializedName("wind_scale")
    val windScale: String,
    @SerializedName("aqi_category")
    val aqiCategory: String?,
    @SerializedName("today_max")
    val todayMax: String,
    @SerializedName("today_min")
    val todayMin: String,
    @SerializedName("tomorrow_summary")
    val tomorrowSummary: String,
    val preference: String
)

/**
 * AI 生活建议响应 DTO。
 */
data class AiAdviceDto(
    val dressing: String,
    val travel: String,
    val sport: String,
    val summary: String,
    @SerializedName("model_name")
    val modelName: String,
    @SerializedName("is_fallback")
    val isFallback: Boolean
)
