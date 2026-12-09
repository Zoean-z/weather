package com.skywhisper.weather.data.remote.dto.weather

import com.google.gson.annotations.SerializedName

/**
 * 和风逐日天气预报接口的响应。
 *
 * @property code 和风业务状态码，成功时为 "200"。
 * @property updateTime 和风最近更新时间，保留 ISO 8601 原文。
 * @property fxLink 和风对应数据页面的链接。
 * @property daily 逐日预报列表，缺失时为 null。
 * @property refer 数据来源与许可声明。
 */
data class DailyResponse(
    @field:SerializedName("code") val code: String? = null,
    @field:SerializedName("updateTime") val updateTime: String? = null,
    @field:SerializedName("fxLink") val fxLink: String? = null,
    @field:SerializedName("daily") val daily: List<DailyDto?>? = null,
    @field:SerializedName("refer") val refer: QWeatherReferDto? = null
)

/**
 * 和风单日天气预报，包含昼夜天气及日月出落时间。
 *
 * @property fxDate 当地预报日期，格式为 YYYY-MM-DD。
 * @property tempMax 最高温度，单位为摄氏度。
 * @property tempMin 最低温度，单位为摄氏度。
 * @property iconDay 白天天气图标编码。
 * @property textDay 白天天气现象描述。
 * @property iconNight 夜间天气图标编码。
 * @property textNight 夜间天气现象描述。
 * @property humidity 相对湿度百分比。
 * @property sunrise 当地日出时间，格式为 HH:mm。
 * @property sunset 当地日落时间，格式为 HH:mm。
 * @property uvIndex 紫外线强度指数。
 * @property moonrise 当地月升时间，格式为 HH:mm。
 * @property moonset 当地月落时间，格式为 HH:mm。
 * @property moonPhase 月相名称。
 * @property moonPhaseIcon 月相图标编码。
 * @property wind360Day 白天风向角度。
 * @property windDirDay 白天风向描述。
 * @property windScaleDay 白天风力等级。
 * @property windSpeedDay 白天风速，单位为公里每小时。
 * @property wind360Night 夜间风向角度。
 * @property windDirNight 夜间风向描述。
 * @property windScaleNight 夜间风力等级。
 * @property windSpeedNight 夜间风速，单位为公里每小时。
 * @property precip 预报全天的总降水量，单位为毫米。
 * @property pressure 气压，单位为百帕。
 * @property vis 能见度，单位为千米。
 * @property cloud 云量百分比。
 */
data class DailyDto(
    @field:SerializedName("fxDate") val fxDate: String? = null,
    @field:SerializedName("tempMax") val tempMax: String? = null,
    @field:SerializedName("tempMin") val tempMin: String? = null,
    @field:SerializedName("iconDay") val iconDay: String? = null,
    @field:SerializedName("textDay") val textDay: String? = null,
    @field:SerializedName("iconNight") val iconNight: String? = null,
    @field:SerializedName("textNight") val textNight: String? = null,
    @field:SerializedName("humidity") val humidity: String? = null,
    @field:SerializedName("sunrise") val sunrise: String? = null,
    @field:SerializedName("sunset") val sunset: String? = null,
    @field:SerializedName("uvIndex") val uvIndex: String? = null,
    @field:SerializedName("moonrise") val moonrise: String? = null,
    @field:SerializedName("moonset") val moonset: String? = null,
    @field:SerializedName("moonPhase") val moonPhase: String? = null,
    @field:SerializedName("moonPhaseIcon") val moonPhaseIcon: String? = null,
    @field:SerializedName("wind360Day") val wind360Day: String? = null,
    @field:SerializedName("windDirDay") val windDirDay: String? = null,
    @field:SerializedName("windScaleDay") val windScaleDay: String? = null,
    @field:SerializedName("windSpeedDay") val windSpeedDay: String? = null,
    @field:SerializedName("wind360Night") val wind360Night: String? = null,
    @field:SerializedName("windDirNight") val windDirNight: String? = null,
    @field:SerializedName("windScaleNight") val windScaleNight: String? = null,
    @field:SerializedName("windSpeedNight") val windSpeedNight: String? = null,
    @field:SerializedName("precip") val precip: String? = null,
    @field:SerializedName("pressure") val pressure: String? = null,
    @field:SerializedName("vis") val vis: String? = null,
    @field:SerializedName("cloud") val cloud: String? = null
)
