package com.skywhisper.weather.data.remote.dto.weather

import com.google.gson.annotations.SerializedName

/**
 * 和风旧版实时空气质量接口的响应。
 *
 * @property code 和风业务状态码，成功时为 "200"。
 * @property updateTime 和风最近更新时间，保留 ISO 8601 原文。
 * @property fxLink 和风对应数据页面的链接。
 * @property now 城市级空气质量实况，缺失时为 null。
 * @property station 监测站空气质量列表，缺失时为 null。
 * @property refer 数据来源与许可声明。
 */
data class AirNowResponse(
    @field:SerializedName("code") val code: String? = null,
    @field:SerializedName("updateTime") val updateTime: String? = null,
    @field:SerializedName("fxLink") val fxLink: String? = null,
    @field:SerializedName("now") val now: AirNowDto? = null,
    @field:SerializedName("station") val station: List<AirStationDto?>? = null,
    @field:SerializedName("refer") val refer: QWeatherReferDto? = null
)

/**
 * 城市级空气质量实况，指数和污染物浓度保留接口原文。
 *
 * @property pubTime 空气质量数据发布时间，保留 ISO 8601 原文。
 * @property aqi 空气质量指数原文。
 * @property level 空气质量指数级别编码。
 * @property category 空气质量类别，例如优或良。
 * @property primary 首要污染物名称。
 * @property pm2p5 PM2.5 浓度原文。
 * @property pm10 PM10 浓度原文。
 * @property no2 二氧化氮浓度原文。
 * @property so2 二氧化硫浓度原文。
 * @property co 一氧化碳浓度原文。
 * @property o3 臭氧浓度原文。
 */
data class AirNowDto(
    @field:SerializedName("pubTime") val pubTime: String? = null,
    @field:SerializedName("aqi") val aqi: String? = null,
    @field:SerializedName("level") val level: String? = null,
    @field:SerializedName("category") val category: String? = null,
    @field:SerializedName("primary") val primary: String? = null,
    @field:SerializedName("pm2p5") val pm2p5: String? = null,
    @field:SerializedName("pm10") val pm10: String? = null,
    @field:SerializedName("no2") val no2: String? = null,
    @field:SerializedName("so2") val so2: String? = null,
    @field:SerializedName("co") val co: String? = null,
    @field:SerializedName("o3") val o3: String? = null
)

/**
 * 单个监测站的空气质量实况与站点标识。
 *
 * @property name 监测站名称。
 * @property id 监测站 ID。
 * @property pubTime 空气质量数据发布时间，保留 ISO 8601 原文。
 * @property aqi 空气质量指数原文。
 * @property level 空气质量指数级别编码。
 * @property category 空气质量类别，例如优或良。
 * @property primary 首要污染物名称。
 * @property pm2p5 PM2.5 浓度原文。
 * @property pm10 PM10 浓度原文。
 * @property no2 二氧化氮浓度原文。
 * @property so2 二氧化硫浓度原文。
 * @property co 一氧化碳浓度原文。
 * @property o3 臭氧浓度原文。
 */
data class AirStationDto(
    @field:SerializedName("name") val name: String? = null,
    @field:SerializedName("id") val id: String? = null,
    @field:SerializedName("pubTime") val pubTime: String? = null,
    @field:SerializedName("aqi") val aqi: String? = null,
    @field:SerializedName("level") val level: String? = null,
    @field:SerializedName("category") val category: String? = null,
    @field:SerializedName("primary") val primary: String? = null,
    @field:SerializedName("pm2p5") val pm2p5: String? = null,
    @field:SerializedName("pm10") val pm10: String? = null,
    @field:SerializedName("no2") val no2: String? = null,
    @field:SerializedName("so2") val so2: String? = null,
    @field:SerializedName("co") val co: String? = null,
    @field:SerializedName("o3") val o3: String? = null
)
