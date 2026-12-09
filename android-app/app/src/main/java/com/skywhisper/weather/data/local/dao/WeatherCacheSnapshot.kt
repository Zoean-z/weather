package com.skywhisper.weather.data.local.dao

import androidx.room.Embedded
import androidx.room.Relation
import com.skywhisper.weather.data.local.entity.DailyForecastCacheEntity
import com.skywhisper.weather.data.local.entity.HourlyForecastCacheEntity
import com.skywhisper.weather.data.local.entity.SavedCityEntity
import com.skywhisper.weather.data.local.entity.WeatherNowCacheEntity

/**
 * Room 在同一读取事务中组装的城市和天气缓存，供仓库层转换为领域模型。
 *
 * @property city 已保存的城市记录。
 * @property now 实时天气缓存，尚未刷新时为 null。
 * @property hourly 该城市的逐小时预报缓存，展示顺序由映射层确定。
 * @property daily 该城市的逐日预报缓存，展示顺序由映射层确定。
 */
data class WeatherCacheSnapshot(
    @Embedded val city: SavedCityEntity,
    @Relation(parentColumn = "city_id", entityColumn = "city_id")
    val now: WeatherNowCacheEntity?,
    @Relation(parentColumn = "city_id", entityColumn = "city_id")
    val hourly: List<HourlyForecastCacheEntity>,
    @Relation(parentColumn = "city_id", entityColumn = "city_id")
    val daily: List<DailyForecastCacheEntity>
)
