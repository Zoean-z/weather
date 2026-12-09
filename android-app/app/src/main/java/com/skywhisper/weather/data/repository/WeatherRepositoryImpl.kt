package com.skywhisper.weather.data.repository

import com.skywhisper.weather.data.local.AppDatabase
import com.skywhisper.weather.data.local.mapper.toDomain
import com.skywhisper.weather.data.remote.WeatherApiService
import com.skywhisper.weather.data.remote.toQWeatherCoordinate
import com.skywhisper.weather.data.remote.dto.weather.toDomain
import com.skywhisper.weather.data.remote.dto.weather.toEntities
import com.skywhisper.weather.data.remote.dto.weather.toEntity
import com.skywhisper.weather.model.WeatherBundle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private const val CACHE_TTL_MILLIS = 30 * 60 * 1000L

/**
 * 从 Room 提供可离线读取的天气数据，并用和风天气响应刷新缓存。
 *
 * @param database 保存城市和天气缓存的 Room 数据库。
 * @property weatherApiService 提供天气、空气质量与预警查询。
 */
class WeatherRepositoryImpl(
    database: AppDatabase,
    private val weatherApiService: WeatherApiService
) : WeatherRepository {
    private val weatherDao = database.weatherDao()
    private val cityDao = database.cityDao()

    /**
     * 持续观察指定城市的天气快照并转换为领域模型。
     *
     * @param cityId 要观察的城市 ID。
     * @return 天气聚合数据流，DAO 未找到城市快照时发出 null。
     */
    override fun observeWeather(cityId: String): Flow<WeatherBundle?> =
        weatherDao.observeWeather(cityId).map { snapshot -> snapshot?.toDomain() }

    /**
     * 刷新指定城市的实时天气和预报，成功后事务化更新本地缓存。
     *
     * @param cityId 要刷新的已保存城市 ID。
     * @param forceRefresh 为 true 时跳过 30 分钟的缓存检查。
     * @return 命中缓存或写入成功时返回成功，主数据获取或写入失败时返回失败并保留旧缓存。
     */
    override suspend fun refreshWeather(cityId: String, forceRefresh: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                if (!forceRefresh) {
                    // 用本地写入时间计算缓存年龄。设备时钟回拨时重新刷新。
                    val cachedNow = weatherDao.getNow(cityId)
                    if (cachedNow != null &&
                        System.currentTimeMillis() - cachedNow.updatedAt in 0L until CACHE_TTL_MILLIS
                    ) {
                        return@withContext Result.success(Unit)
                    }
                }

                val city = checkNotNull(cityDao.getById(cityId)) { "请先添加要刷新的城市" }
                val latitude = city.lat.toQWeatherCoordinate()
                val longitude = city.lon.toQWeatherCoordinate()

                coroutineScope {
                    // 先启动三个主请求，再启动附带请求，统一等待本次刷新的数据。
                    val nowRequest = async { weatherApiService.getWeatherNow(cityId) }
                    val hourlyRequest = async {
                        checkNotNull(weatherApiService.getHourlyForecast(cityId).toEntities(cityId)) {
                            "逐小时预报暂不可用，请稍后重试"
                        }
                    }
                    val dailyRequest = async {
                        checkNotNull(weatherApiService.getDailyForecast(cityId).toEntities(cityId)) {
                            "逐日预报暂不可用，请稍后重试"
                        }
                    }
                    // 空气质量与预警暂不可用时，主数据仍可以刷新。
                    val airRequest = async {
                        readOptionalWeather {
                            weatherApiService.getAirNow(latitude, longitude)
                        }
                    }
                    val warningRequest = async {
                        readOptionalWeather {
                            weatherApiService.getWarnings(latitude, longitude).toDomain().firstOrNull()
                        }
                    }

                    val nowResponse = nowRequest.await()
                    val hourly = hourlyRequest.await()
                    val daily = dailyRequest.await()
                    val now = checkNotNull(
                        nowResponse.toEntity(cityId, air = airRequest.await(), warning = warningRequest.await())
                    ) { "实时天气暂不可用，请稍后重试" }

                    // 三类主数据均有效时才进入 DAO 写入事务，失败时保留原缓存。
                    weatherDao.replaceWeather(now, hourly, daily)
                }
                Result.success(Unit)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Result.failure(exception)
            }
        }

    /**
     * 读取空气质量或预警等附带数据，保留调用方的协程取消语义。
     *
     * @param T 附带数据的类型。
     * @param request 获取并校验附带数据的挂起操作。
     * @return 可用的附带数据，缺失或请求异常时返回 null。
     */
    private suspend fun <T> readOptionalWeather(request: suspend () -> T?): T? = try {
        request()
    } catch (_: Exception) {
        // 单个附带请求的异常降级为 null，调用方取消时结束刷新。
        currentCoroutineContext().ensureActive()
        null
    }
}
