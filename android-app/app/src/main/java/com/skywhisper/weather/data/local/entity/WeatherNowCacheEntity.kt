package com.skywhisper.weather.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

/**
 * 某个关注城市的最新实时天气、空气质量和一条预警摘要。
 *
 * @property cityId 所属城市 ID，同时作为主键和外键。
 * @property temp 当前温度原文，单位为摄氏度。
 * @property feelsLike 体感温度原文，单位为摄氏度。
 * @property icon 和风天气图标编码。
 * @property text 天气现象描述。
 * @property windDir 风向。
 * @property windScale 风力等级。
 * @property humidity 相对湿度原文，单位为百分比。
 * @property precip 当前小时降水量原文，单位为毫米。
 * @property pressure 气压原文，单位为百帕。
 * @property vis 能见度原文，单位为千米。
 * @property aqi 空气质量指数，缺失时为 null。
 * @property aqiCategory 空气质量等级，缺失时为 null。
 * @property warningTitle 预警标题，无预警时为 null。
 * @property warningLevel 预警等级，无预警时为 null。
 * @property obsTime 气象站观测时间原文。
 * @property updatedAt 本地缓存写入时间，使用 Unix 毫秒时间戳。
 * @property warningTypeName 预警事件类型，旧缓存或无预警时为 null。
 * @property warningText 预警正文，旧缓存或无预警时为 null。
 */
@Entity(
    tableName = "weather_now_cache",
    foreignKeys = [
        ForeignKey(
            entity = SavedCityEntity::class,
            parentColumns = ["city_id"],
            childColumns = ["city_id"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class WeatherNowCacheEntity(
    @PrimaryKey @ColumnInfo(name = "city_id") val cityId: String,
    val temp: String,
    @ColumnInfo(name = "feels_like") val feelsLike: String,
    val icon: String,
    val text: String,
    @ColumnInfo(name = "wind_dir") val windDir: String,
    @ColumnInfo(name = "wind_scale") val windScale: String,
    val humidity: String,
    val precip: String,
    val pressure: String,
    val vis: String,
    val aqi: Int? = null,
    @ColumnInfo(name = "aqi_category") val aqiCategory: String? = null,
    @ColumnInfo(name = "warning_title") val warningTitle: String? = null,
    @ColumnInfo(name = "warning_level") val warningLevel: String? = null,
    @ColumnInfo(name = "obs_time") val obsTime: String,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "warning_type_name") val warningTypeName: String? = null,
    @ColumnInfo(name = "warning_text") val warningText: String? = null
)
