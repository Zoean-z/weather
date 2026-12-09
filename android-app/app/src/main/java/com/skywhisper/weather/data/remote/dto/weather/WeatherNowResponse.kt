package com.skywhisper.weather.data.remote.dto.weather

import com.google.gson.annotations.SerializedName

/**
 * 和风实时天气接口的响应，保留业务状态与观测数据。
 *
 * @property code 和风业务状态码，成功时为 "200"。
 * @property updateTime 和风最近更新时间，保留 ISO 8601 原文。
 * @property fxLink 和风对应数据页面的链接。
 * @property now 实时观测数据，缺失时为 null。
 * @property refer 数据来源与许可声明。
 */
data class WeatherNowResponse(
    @field:SerializedName("code") val code: String? = null,
    @field:SerializedName("updateTime") val updateTime: String? = null,
    @field:SerializedName("fxLink") val fxLink: String? = null,
    @field:SerializedName("now") val now: WeatherNowDto? = null,
    @field:SerializedName("refer") val refer: QWeatherReferDto? = null
)

/**
 * 和风气象站的实时观测记录，气象数值保留接口原文。
 *
 * @property obsTime 气象站观测时间，保留 ISO 8601 原文。
 * @property temp 当前温度，单位为摄氏度。
 * @property feelsLike 体感温度，单位为摄氏度。
 * @property icon 天气现象图标编码。
 * @property text 天气现象描述。
 * @property wind360 风向角度。
 * @property windDir 风向描述。
 * @property windScale 风力等级。
 * @property windSpeed 风速，单位为公里每小时。
 * @property humidity 相对湿度百分比。
 * @property precip 过去一小时的降水量，单位为毫米。
 * @property pressure 气压，单位为百帕。
 * @property vis 能见度，单位为千米。
 * @property cloud 云量百分比。
 * @property dew 露点温度，单位为摄氏度。
 */
data class WeatherNowDto(
    @field:SerializedName("obsTime") val obsTime: String? = null,
    @field:SerializedName("temp") val temp: String? = null,
    @field:SerializedName("feelsLike") val feelsLike: String? = null,
    @field:SerializedName("icon") val icon: String? = null,
    @field:SerializedName("text") val text: String? = null,
    @field:SerializedName("wind360") val wind360: String? = null,
    @field:SerializedName("windDir") val windDir: String? = null,
    @field:SerializedName("windScale") val windScale: String? = null,
    @field:SerializedName("windSpeed") val windSpeed: String? = null,
    @field:SerializedName("humidity") val humidity: String? = null,
    @field:SerializedName("precip") val precip: String? = null,
    @field:SerializedName("pressure") val pressure: String? = null,
    @field:SerializedName("vis") val vis: String? = null,
    @field:SerializedName("cloud") val cloud: String? = null,
    @field:SerializedName("dew") val dew: String? = null
)
