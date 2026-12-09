package com.skywhisper.weather.data.remote.dto.weather

import com.skywhisper.weather.data.local.entity.DailyForecastCacheEntity
import com.skywhisper.weather.data.local.entity.HourlyForecastCacheEntity
import com.skywhisper.weather.data.local.entity.SavedCityEntity
import com.skywhisper.weather.data.local.entity.WeatherNowCacheEntity
import com.skywhisper.weather.data.local.mapper.toDomain
import com.skywhisper.weather.data.local.mapper.toEntity
import com.skywhisper.weather.model.City
import com.skywhisper.weather.model.DailyForecast
import com.skywhisper.weather.model.HourlyForecast
import com.skywhisper.weather.model.WeatherAlert
import com.skywhisper.weather.model.WeatherNow
import java.time.LocalDate
import java.time.OffsetDateTime
import kotlin.math.roundToInt

private const val SUCCESS_CODE = "200"
private const val HOURLY_FORECAST_COUNT = 24
private const val DAILY_FORECAST_COUNT = 7
private const val CHINA_AQI_CODE = "cn-mee"

/**
 * 将成功的实时天气响应转换为 Room 缓存，可合并同一城市的空气质量和预警摘要。
 *
 * @receiver 包含业务状态码及实时天气数据的响应。
 * @param cityId 本次查询使用的和风城市 ID。
 * @param updatedAt 本地缓存写入的 Unix 毫秒时间戳。
 * @param air 可选的同城空气质量响应。
 * @param warning 仓库选定的一条同城预警，正文随实况一起缓存。
 * @return 实况响应有效时返回缓存实体，业务失败或关键字段无效时返回 null。
 */
fun WeatherNowResponse.toEntity(
    cityId: String,
    updatedAt: Long = System.currentTimeMillis(),
    air: AirNowResponse? = null,
    warning: WeatherAlert? = null
): WeatherNowCacheEntity? {
    if (code != SUCCESS_CODE) return null
    val observation = now ?: return null
    // 实况关键字段无效时保留此前的缓存。
    val obsTime = observation.obsTime?.takeIf {
        runCatching { OffsetDateTime.parse(it) }.isSuccess
    } ?: return null
    val temperature = observation.temp?.takeIf { it.trim().toIntOrNull() != null } ?: return null
    val airNow = air?.indexes?.firstOrNull { it?.code == CHINA_AQI_CODE }
    val aqi = airNow?.aqi?.takeIf { it in 0.0..500.0 }?.roundToInt()
    // 文本列保留接口原文，由 LocalMappers 统一解析。
    return WeatherNowCacheEntity(
        cityId = cityId,
        temp = temperature,
        feelsLike = observation.feelsLike.orEmpty(),
        icon = observation.icon.orEmpty(),
        text = observation.text.orEmpty(),
        windDir = observation.windDir.orEmpty(),
        windScale = observation.windScale.orEmpty(),
        humidity = observation.humidity.orEmpty(),
        precip = observation.precip.orEmpty(),
        pressure = observation.pressure.orEmpty(),
        vis = observation.vis.orEmpty(),
        aqi = aqi,
        aqiCategory = airNow?.category?.takeIf { it.isNotBlank() },
        warningTitle = warning?.title,
        warningLevel = warning?.level,
        warningTypeName = warning?.typeName,
        warningText = warning?.text,
        obsTime = obsTime,
        updatedAt = updatedAt
    )
}

/**
 * 复用本地映射，将实时天气响应转换为领域模型。
 *
 * @receiver 包含业务状态码及实时天气数据的响应。
 * @param cityId 本次查询使用的和风城市 ID。
 * @param updatedAt 本地缓存写入的 Unix 毫秒时间戳。
 * @param air 可选的同城空气质量响应。
 * @return 实时天气领域模型，业务失败或关键字段无效时返回 null。
 */
fun WeatherNowResponse.toDomain(
    cityId: String,
    updatedAt: Long = System.currentTimeMillis(),
    air: AirNowResponse? = null
): WeatherNow? = toEntity(cityId, updatedAt, air)?.toDomain()

/**
 * 将成功的逐小时响应转换为 Room 缓存记录，保留预报时间和数值原文。
 *
 * @receiver 包含业务状态码及逐小时预报的响应。
 * @param cityId 预报所属的已保存城市 ID。
 * @return 24 条有效且时间不同的逐小时预报，响应不完整时返回 null。
 */
fun HourlyResponse.toEntities(cityId: String): List<HourlyForecastCacheEntity>? {
    if (code != SUCCESS_CODE) return null
    // 覆盖缓存前要求预报完整，避免少量有效记录清掉旧快照。
    return hourly?.mapNotNull { it?.toEntity(cityId) }
        ?.distinctBy { it.fxTime }
        ?.takeIf { it.size == HOURLY_FORECAST_COUNT }
}

/**
 * 将逐小时响应转换为领域模型，由本地映射生成小时标签。
 *
 * @receiver 包含业务状态码及逐小时预报的响应。
 * @param cityId 预报所属的城市 ID。
 * @return 逐小时领域模型列表，响应不完整或业务失败时返回 null。
 */
fun HourlyResponse.toDomain(cityId: String): List<HourlyForecast>? =
    toEntities(cityId)?.map { it.toDomain() }

/**
 * 将成功的逐日响应转换为 Room 缓存记录，保留日期和数值原文。
 *
 * @receiver 包含业务状态码及逐日预报的响应。
 * @param cityId 预报所属的已保存城市 ID。
 * @return 7 条有效且日期不同的逐日预报，响应不完整时返回 null。
 */
fun DailyResponse.toEntities(cityId: String): List<DailyForecastCacheEntity>? {
    if (code != SUCCESS_CODE) return null
    return daily?.mapNotNull { it?.toEntity(cityId) }
        ?.distinctBy { it.fxDate }
        ?.takeIf { it.size == DAILY_FORECAST_COUNT }
}

/**
 * 将逐日响应转换为领域模型，由本地映射生成日期标签。
 *
 * @receiver 包含业务状态码及逐日预报的响应。
 * @param cityId 预报所属的城市 ID。
 * @param today 判断今天和明天的基准日期，默认使用设备本地日期。
 * @return 逐日领域模型列表，响应不完整或业务失败时返回 null。
 */
fun DailyResponse.toDomain(
    cityId: String,
    today: LocalDate = LocalDate.now()
): List<DailyForecast>? = toEntities(cityId)?.map { it.toDomain(today) }

/**
 * 将现行预警映射为领域模型，剔除已撤销或被更新替代的预警。
 *
 * @receiver 新版和风天气预警响应。
 * @return 可展示的预警列表，无预警时返回空列表。
 */
fun WarningResponse.toDomain(): List<WeatherAlert> {
    if (metadata?.zeroResult == true) return emptyList()
    val candidates = alerts.orEmpty().filterNotNull()
    val replacedIds = candidates.flatMap { it.messageType?.supersedes.orEmpty() }.toSet()
    return candidates
        .filter { it.messageType?.code != "cancel" && it.id !in replacedIds }
        .mapNotNull { it.toDomain() }
}

/**
 * 将成功的城市搜索响应转换为可展示、可保存的城市领域模型。
 *
 * @receiver 包含业务状态码及城市位置的响应。
 * @return 具备名称、ID 与有效坐标的城市列表，业务失败或缺少位置列表时返回 null。
 */
fun CityLookupResponse.toDomain(): List<City>? {
    if (code != SUCCESS_CODE) return null
    return location?.mapNotNull { it?.toDomain() }
}

/**
 * 用本地城市映射为搜索结果生成候选关注城市实体，供仓库选择后写入。
 *
 * @receiver 包含业务状态码及城市位置的响应。
 * @param createdAt 添加关注城市的 Unix 毫秒时间戳。
 * @return 候选关注城市实体列表，业务失败或缺少位置列表时返回 null。
 */
fun CityLookupResponse.toEntities(
    createdAt: Long = System.currentTimeMillis()
): List<SavedCityEntity>? = toDomain()?.map { it.toEntity(createdAt) }

/**
 * 将一条逐小时预报的原始字段复制到本地缓存格式。
 *
 * @receiver 单条和风逐小时预报。
 * @param cityId 预报所属的城市 ID。
 * @return 待写入 Room 的逐小时预报缓存记录，时间或温度无效时返回 null。
 */
private fun HourlyDto.toEntity(cityId: String): HourlyForecastCacheEntity? {
    val forecastTime = fxTime?.takeIf {
        runCatching { OffsetDateTime.parse(it) }.isSuccess
    } ?: return null
    val temperature = temp?.takeIf { it.trim().toIntOrNull() != null } ?: return null
    return HourlyForecastCacheEntity(
        cityId = cityId,
        fxTime = forecastTime,
        temp = temperature,
        icon = icon.orEmpty(),
        text = text.orEmpty(),
        humidity = humidity.orEmpty(),
        pop = pop.orEmpty()
    )
}

/**
 * 将一条逐日预报的原始字段复制到本地缓存格式。
 *
 * @receiver 单条和风逐日预报。
 * @param cityId 预报所属的城市 ID。
 * @return 待写入 Room 的逐日预报缓存记录，日期或温度无效时返回 null。
 */
private fun DailyDto.toEntity(cityId: String): DailyForecastCacheEntity? {
    val forecastDate = fxDate?.takeIf {
        runCatching { LocalDate.parse(it) }.isSuccess
    } ?: return null
    val high = tempMax?.takeIf { it.trim().toIntOrNull() != null } ?: return null
    val low = tempMin?.takeIf { it.trim().toIntOrNull() != null } ?: return null
    return DailyForecastCacheEntity(
        cityId = cityId,
        fxDate = forecastDate,
        tempMax = high,
        tempMin = low,
        iconDay = iconDay.orEmpty(),
        textDay = textDay.orEmpty(),
        textNight = textNight.orEmpty(),
        humidity = humidity.orEmpty(),
        sunrise = sunrise.orEmpty(),
        sunset = sunset.orEmpty(),
        uvIndex = uvIndex.orEmpty()
    )
}

/**
 * 将单条新版预警映射到冻结领域模型。
 *
 * @receiver 单条和风预警数据。
 * @return 含标题、等级、类型和正文的预警，标题缺失时返回 null。
 */
private fun WarningDto.toDomain(): WeatherAlert? {
    val title = headline?.takeIf { it.isNotBlank() } ?: return null
    val colorCode = color?.code?.trim()
    val alertLevel = when (colorCode?.lowercase()) {
        "white" -> "白色"
        "blue" -> "蓝色"
        "green" -> "绿色"
        "yellow" -> "黄色"
        "orange" -> "橙色"
        "red" -> "红色"
        "black" -> "黑色"
        else -> colorCode.orEmpty()
    }
    return WeatherAlert(title, alertLevel, eventType?.name.orEmpty(), description.orEmpty())
}

/**
 * 将一条符合保存要求的 Geo 位置转换为城市领域模型。
 *
 * @receiver 单条和风城市搜索结果。
 * @return 城市领域模型，名称或 ID 缺失、坐标无效时返回 null。
 */
private fun CityLocationDto.toDomain(): City? {
    val cityId = id?.takeIf { it.isNotBlank() } ?: return null
    val cityName = name?.takeIf { it.isNotBlank() } ?: return null
    // 冻结模型的坐标不可空，跳过无效坐标以免把未知位置保存到零经纬度。
    val latitude = lat?.trim()?.toDoubleOrNull()?.takeIf { it in -90.0..90.0 } ?: return null
    val longitude = lon?.trim()?.toDoubleOrNull()?.takeIf { it in -180.0..180.0 } ?: return null
    return City(
        cityId = cityId,
        name = cityName,
        adm1 = adm1.orEmpty(),
        adm2 = adm2.orEmpty(),
        lat = latitude,
        lon = longitude
    )
}
