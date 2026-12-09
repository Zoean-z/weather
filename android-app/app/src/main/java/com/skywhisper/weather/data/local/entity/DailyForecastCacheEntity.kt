package com.skywhisper.weather.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 某个关注城市的一条逐日预报缓存，包含日出日落时间。
 *
 * @property id 本地自增主键，新增记录时使用 0。
 * @property cityId 所属城市 ID。
 * @property fxDate 和风天气返回的预报日期，格式为 YYYY-MM-DD。
 * @property tempMax 最高温度原文，单位为摄氏度。
 * @property tempMin 最低温度原文，单位为摄氏度。
 * @property iconDay 白天天气图标编码。
 * @property textDay 白天天气现象描述。
 * @property textNight 夜间天气现象描述。
 * @property humidity 相对湿度原文，单位为百分比。
 * @property sunrise 日出时间，格式为 HH:mm。
 * @property sunset 日落时间，格式为 HH:mm。
 * @property uvIndex 紫外线指数原文。
 */
@Entity(
    tableName = "daily_forecast_cache",
    foreignKeys = [
        ForeignKey(
            entity = SavedCityEntity::class,
            parentColumns = ["city_id"],
            childColumns = ["city_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["city_id"], name = "idx_daily_city")]
)
data class DailyForecastCacheEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "city_id") val cityId: String,
    @ColumnInfo(name = "fx_date") val fxDate: String,
    @ColumnInfo(name = "temp_max") val tempMax: String,
    @ColumnInfo(name = "temp_min") val tempMin: String,
    @ColumnInfo(name = "icon_day") val iconDay: String,
    @ColumnInfo(name = "text_day") val textDay: String,
    @ColumnInfo(name = "text_night") val textNight: String,
    val humidity: String,
    val sunrise: String,
    val sunset: String,
    @ColumnInfo(name = "uv_index") val uvIndex: String
)
