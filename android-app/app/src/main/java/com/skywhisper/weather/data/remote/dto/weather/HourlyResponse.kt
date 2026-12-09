package com.skywhisper.weather.data.remote.dto.weather

import com.google.gson.annotations.SerializedName

/**
 * 和风逐小时天气预报接口的响应。
 *
 * @property code 和风业务状态码，成功时为 "200"。
 * @property updateTime 和风最近更新时间，保留 ISO 8601 原文。
 * @property fxLink 和风对应数据页面的链接。
 * @property hourly 逐小时预报列表，缺失时为 null。
 * @property refer 数据来源与许可声明。
 */
data class HourlyResponse(
    @field:SerializedName("code") val code: String? = null,
    @field:SerializedName("updateTime") val updateTime: String? = null,
    @field:SerializedName("fxLink") val fxLink: String? = null,
    @field:SerializedName("hourly") val hourly: List<HourlyDto?>? = null,
    @field:SerializedName("refer") val refer: QWeatherReferDto? = null
)

/**
 * 和风单条逐小时天气预报，保留预报时间与数值原文。
 *
 * @property fxTime 含时区偏移的 ISO 8601 预报时间。
 * @property temp 预报温度，单位为摄氏度。
 * @property icon 天气现象图标编码。
 * @property text 天气现象描述。
 * @property humidity 相对湿度百分比。
 * @property pop 降水概率百分比。
 * @property wind360 风向角度。
 * @property windDir 风向描述。
 * @property windScale 风力等级。
 * @property windSpeed 风速，单位为公里每小时。
 * @property precip 预报小时内的累计降水量，单位为毫米。
 * @property pressure 气压，单位为百帕。
 * @property cloud 云量百分比。
 * @property dew 露点温度，单位为摄氏度。
 * @property uvIndex 紫外线强度指数。
 */
data class HourlyDto(
    @field:SerializedName("fxTime") val fxTime: String? = null,
    @field:SerializedName("temp") val temp: String? = null,
    @field:SerializedName("icon") val icon: String? = null,
    @field:SerializedName("text") val text: String? = null,
    @field:SerializedName("humidity") val humidity: String? = null,
    @field:SerializedName("pop") val pop: String? = null,
    @field:SerializedName("wind360") val wind360: String? = null,
    @field:SerializedName("windDir") val windDir: String? = null,
    @field:SerializedName("windScale") val windScale: String? = null,
    @field:SerializedName("windSpeed") val windSpeed: String? = null,
    @field:SerializedName("precip") val precip: String? = null,
    @field:SerializedName("pressure") val pressure: String? = null,
    @field:SerializedName("cloud") val cloud: String? = null,
    @field:SerializedName("dew") val dew: String? = null,
    @field:SerializedName("uvIndex") val uvIndex: String? = null
)
