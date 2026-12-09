package com.skywhisper.weather.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 某个关注城市的一条逐小时预报缓存。
 *
 * @property id 本地自增主键，新增记录时使用 0。
 * @property cityId 所属城市 ID。
 * @property fxTime 和风天气返回的 ISO 8601 预报时间。
 * @property temp 温度原文，单位为摄氏度。
 * @property icon 和风天气图标编码。
 * @property text 天气现象描述。
 * @property humidity 相对湿度原文，单位为百分比。
 * @property pop 降水概率原文，单位为百分比。
 */
@Entity(
    tableName = "hourly_forecast_cache",
    foreignKeys = [
        ForeignKey(
            entity = SavedCityEntity::class,
            parentColumns = ["city_id"],
            childColumns = ["city_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["city_id"], name = "idx_hourly_city")]
)
data class HourlyForecastCacheEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "city_id") val cityId: String,
    @ColumnInfo(name = "fx_time") val fxTime: String,
    val temp: String,
    val icon: String,
    val text: String,
    val humidity: String,
    val pop: String
)
