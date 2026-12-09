package com.skywhisper.weather.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.skywhisper.weather.data.local.entity.DailyForecastCacheEntity
import com.skywhisper.weather.data.local.entity.HourlyForecastCacheEntity
import com.skywhisper.weather.data.local.entity.WeatherNowCacheEntity
import kotlinx.coroutines.flow.Flow

/**
 * 读取实时天气和聚合快照，并以事务写入或清除指定城市的天气缓存。
 */
@Dao
abstract class WeatherDao {
    /**
     * 持续观察指定城市的实时天气缓存。
     *
     * @param cityId 要观察的城市 ID。
     * @return 实时天气数据流，缓存不存在时发出 null。
     */
    @Query("SELECT * FROM weather_now_cache WHERE city_id = :cityId")
    abstract fun observeNow(cityId: String): Flow<WeatherNowCacheEntity?>

    /**
     * 查询指定城市最近一次写入的实时天气缓存。
     *
     * @param cityId 要查询的城市 ID。
     * @return 最新的实时天气缓存，无缓存时为 null。
     */
    @Query("SELECT * FROM weather_now_cache WHERE city_id = :cityId")
    abstract suspend fun getNow(cityId: String): WeatherNowCacheEntity?

    /**
     * 持续观察城市与三类天气缓存，每次发出同一读取事务中的快照。
     *
     * @param cityId 要观察的城市 ID。
     * @return 天气快照数据流，城市未保存或已删除时发出 null。
     */
    @Transaction
    @Query("SELECT * FROM saved_cities WHERE city_id = :cityId")
    abstract fun observeWeather(cityId: String): Flow<WeatherCacheSnapshot?>

    /**
     * 一次性读取城市、实时天气、逐小时预报和逐日预报。
     *
     * @param cityId 要查询的城市 ID。
     * @return 同一读取事务中的快照，城市未保存时为 null。
     */
    @Transaction
    @Query("SELECT * FROM saved_cities WHERE city_id = :cityId")
    abstract suspend fun getWeather(cityId: String): WeatherCacheSnapshot?

    /**
     * 写入指定城市的实时天气，已有记录时按城市主键更新。
     *
     * @param now 实时天气缓存，所属城市必须已保存。
     * @return 完成后返回 Unit。
     */
    @Upsert
    abstract suspend fun upsertNow(now: WeatherNowCacheEntity)

    /**
     * 原子覆盖指定城市的逐小时预报，传入空列表时清空该城市的旧逐小时预报。
     *
     * @param cityId 要更新的城市 ID。
     * @param forecasts 新的逐小时预报，所有记录均须属于该城市。
     * @return 完成后返回 Unit。
     * @throws IllegalArgumentException 预报含有其他城市的记录。
     */
    @Transaction
    open suspend fun replaceHourly(cityId: String, forecasts: List<HourlyForecastCacheEntity>) {
        require(forecasts.all { it.cityId == cityId }) { "逐小时预报必须属于指定城市" }
        // 批量插入失败时整笔事务回滚，原有预报得以保留。
        deleteHourly(cityId)
        insertHourly(forecasts)
    }

    /**
     * 原子覆盖指定城市的逐日预报，传入空列表时清空该城市的旧逐日预报。
     *
     * @param cityId 要更新的城市 ID。
     * @param forecasts 新的逐日预报，所有记录均须属于该城市。
     * @return 完成后返回 Unit。
     * @throws IllegalArgumentException 预报含有其他城市的记录。
     */
    @Transaction
    open suspend fun replaceDaily(cityId: String, forecasts: List<DailyForecastCacheEntity>) {
        require(forecasts.all { it.cityId == cityId }) { "逐日预报必须属于指定城市" }
        // 删除与插入在同一事务中完成，观察端只会读到已提交的数据。
        deleteDaily(cityId)
        insertDaily(forecasts)
    }

    /**
     * 将一次完整刷新得到的实时天气与两类预报一并写入。
     *
     * @param now 实时天气缓存，其城市 ID 指定本次刷新的目标城市。
     * @param hourly 同一城市的新逐小时预报。
     * @param daily 同一城市的新逐日预报。
     * @return 完成后返回 Unit。
     * @throws IllegalArgumentException 任一批预报含有其他城市的记录。
     */
    @Transaction
    open suspend fun replaceWeather(
        now: WeatherNowCacheEntity,
        hourly: List<HourlyForecastCacheEntity>,
        daily: List<DailyForecastCacheEntity>
    ) {
        // 合并为一笔写入事务，任一批写入失败都会保留整批旧缓存。
        upsertNow(now)
        replaceHourly(now.cityId, hourly)
        replaceDaily(now.cityId, daily)
    }

    /**
     * 清除指定城市的实时天气和两类预报缓存。
     *
     * @param cityId 要清除天气缓存的城市 ID。
     * @return 完成后返回 Unit。
     */
    @Transaction
    open suspend fun deleteByCityId(cityId: String) {
        deleteNow(cityId)
        deleteHourly(cityId)
        deleteDaily(cityId)
    }

    /**
     * 批量插入逐小时预报，约束冲突时抛出异常以回滚覆盖事务。
     *
     * @param forecasts 要插入的逐小时预报记录。
     * @return 完成后返回 Unit。
     */
    @Insert
    protected abstract suspend fun insertHourly(forecasts: List<HourlyForecastCacheEntity>)

    /**
     * 批量插入逐日预报，约束冲突时抛出异常以回滚覆盖事务。
     *
     * @param forecasts 要插入的逐日预报记录。
     * @return 完成后返回 Unit。
     */
    @Insert
    protected abstract suspend fun insertDaily(forecasts: List<DailyForecastCacheEntity>)

    /**
     * 删除指定城市的实时天气缓存。
     *
     * @param cityId 所属城市 ID。
     * @return 完成后返回 Unit。
     */
    @Query("DELETE FROM weather_now_cache WHERE city_id = :cityId")
    protected abstract suspend fun deleteNow(cityId: String)

    /**
     * 删除指定城市的逐小时预报。
     *
     * @param cityId 所属城市 ID。
     * @return 完成后返回 Unit。
     */
    @Query("DELETE FROM hourly_forecast_cache WHERE city_id = :cityId")
    protected abstract suspend fun deleteHourly(cityId: String)

    /**
     * 删除指定城市的逐日预报。
     *
     * @param cityId 所属城市 ID。
     * @return 完成后返回 Unit。
     */
    @Query("DELETE FROM daily_forecast_cache WHERE city_id = :cityId")
    protected abstract suspend fun deleteDaily(cityId: String)
}
