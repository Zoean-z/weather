package com.skywhisper.weather.data.remote.dto.weather

import com.google.gson.annotations.SerializedName

/**
 * 和风 GeoAPI 城市搜索接口的响应。
 *
 * @property code 和风业务状态码，成功时为 "200"。
 * @property location 匹配的地理位置列表，缺失时为 null。
 * @property refer 数据来源与许可声明。
 */
data class CityLookupResponse(
    @field:SerializedName("code") val code: String? = null,
    @field:SerializedName("location") val location: List<CityLocationDto?>? = null,
    @field:SerializedName("refer") val refer: QWeatherReferDto? = null
)

/**
 * 和风 GeoAPI 返回的一条地理位置及其行政区信息。
 *
 * @property id 和风位置 ID，用于后续天气查询。
 * @property name 城市或区县名称。
 * @property adm1 一级行政区名称。
 * @property adm2 上级行政区名称。
 * @property lat 纬度原文。
 * @property lon 经度原文。
 * @property country 国家或地区名称。
 * @property tz 当地时区名称。
 * @property utcOffset 当地时间与 UTC 的偏移量。
 * @property isDst 是否采用夏令时的标记。
 * @property type 位置类型。
 * @property rank 位置的排序权重。
 * @property fxLink 该位置在和风天气页面中的链接。
 */
data class CityLocationDto(
    @field:SerializedName("id") val id: String? = null,
    @field:SerializedName("name") val name: String? = null,
    @field:SerializedName("adm1") val adm1: String? = null,
    @field:SerializedName("adm2") val adm2: String? = null,
    @field:SerializedName("lat") val lat: String? = null,
    @field:SerializedName("lon") val lon: String? = null,
    @field:SerializedName("country") val country: String? = null,
    @field:SerializedName("tz") val tz: String? = null,
    @field:SerializedName("utcOffset") val utcOffset: String? = null,
    @field:SerializedName("isDst") val isDst: String? = null,
    @field:SerializedName("type") val type: String? = null,
    @field:SerializedName("rank") val rank: String? = null,
    @field:SerializedName("fxLink") val fxLink: String? = null
)
