package com.skywhisper.weather.data.local.mapper

import com.skywhisper.weather.data.local.dao.WeatherCacheSnapshot
import com.skywhisper.weather.data.local.entity.AiAdviceCacheEntity
import com.skywhisper.weather.data.local.entity.DailyForecastCacheEntity
import com.skywhisper.weather.data.local.entity.HourlyForecastCacheEntity
import com.skywhisper.weather.data.local.entity.SavedCityEntity
import com.skywhisper.weather.data.local.entity.WeatherNowCacheEntity
import com.skywhisper.weather.model.AiAdvice
import com.skywhisper.weather.model.City
import com.skywhisper.weather.model.DailyForecast
import com.skywhisper.weather.model.HourlyForecast
import com.skywhisper.weather.model.WeatherAlert
import com.skywhisper.weather.model.WeatherBundle
import com.skywhisper.weather.model.WeatherCondition
import com.skywhisper.weather.model.WeatherNow
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeParseException
import java.time.format.TextStyle
import java.util.Locale

private const val LOCAL_RULE_ENGINE = "local_rule_engine"
private const val LOCAL_FALLBACK = "local_fallback"

/**
 * 将已保存的城市记录转换成领域模型。
 *
 * @receiver 关注城市记录。
 * @return 包含默认标记和排序序号的城市领域对象。
 */
fun SavedCityEntity.toDomain(): City = City(
    cityId = cityId,
    name = cityName,
    adm1 = adm1,
    adm2 = adm2,
    lat = lat,
    lon = lon,
    isDefault = isDefault,
    sortOrder = sortOrder
)

/**
 * 将城市领域模型转换成可持久化的关注城市记录。
 *
 * @receiver 要保存的城市。
 * @param createdAt 添加城市的 Unix 毫秒时间戳，更新城市时应传入原记录的值。
 * @return 对应的关注城市实体。
 */
fun City.toEntity(createdAt: Long = System.currentTimeMillis()): SavedCityEntity = SavedCityEntity(
    cityId = cityId,
    cityName = name,
    adm1 = adm1,
    adm2 = adm2,
    lat = lat,
    lon = lon,
    isDefault = isDefault,
    sortOrder = sortOrder,
    createdAt = createdAt
)

/**
 * 将实时天气缓存转换成领域模型，从图标编码推导天气分类。
 *
 * @receiver 实时天气缓存记录。
 * @return 实时天气领域对象，无法解析的非空数值字段以零兜底。
 */
fun WeatherNowCacheEntity.toDomain(): WeatherNow = WeatherNow(
    cityId = cityId,
    temp = temp.toWeatherInt(),
    feelsLike = feelsLike.toWeatherInt(),
    iconCode = icon,
    condition = WeatherCondition.fromQWeatherIcon(icon),
    text = text,
    windDir = windDir,
    windScale = windScale,
    humidity = humidity.toWeatherInt(),
    // 过滤非有限数值，避免降水量参与计算时产生 NaN 或无穷大。
    precip = precip.trim().toDoubleOrNull()?.takeIf { it.isFinite() } ?: 0.0,
    pressure = pressure.toWeatherInt(),
    vis = vis.toWeatherInt(),
    aqi = aqi,
    aqiCategory = aqiCategory,
    obsTime = obsTime,
    updatedAt = updatedAt
)

/**
 * 将实时天气领域模型转换为缓存实体，按表结构将气象数值写为文本。
 *
 * @receiver 要缓存的实时天气。
 * @param warning 要随实时天气缓存的一条预警，无预警时传 null。
 * @return 含可选预警详情的实时天气缓存实体。
 */
fun WeatherNow.toEntity(warning: WeatherAlert? = null): WeatherNowCacheEntity = WeatherNowCacheEntity(
    cityId = cityId,
    temp = temp.toString(),
    feelsLike = feelsLike.toString(),
    icon = iconCode,
    text = text,
    windDir = windDir,
    windScale = windScale,
    humidity = humidity.toString(),
    precip = precip.toString(),
    pressure = pressure.toString(),
    vis = vis.toString(),
    aqi = aqi,
    aqiCategory = aqiCategory,
    warningTitle = warning?.title,
    warningLevel = warning?.level,
    warningTypeName = warning?.typeName,
    warningText = warning?.text,
    obsTime = obsTime,
    updatedAt = updatedAt
)

/**
 * 从实时天气缓存恢复一条可离线展示的预警。
 *
 * @receiver 实时天气缓存记录。
 * @return 标题缺失时为 null，旧缓存中尚未保存的详情以空字符串表示。
 */
fun WeatherNowCacheEntity.toDomainAlert(): WeatherAlert? {
    val title = warningTitle?.takeIf { it.isNotBlank() } ?: return null
    return WeatherAlert(
        title = title,
        level = warningLevel.orEmpty(),
        typeName = warningTypeName.orEmpty(),
        text = warningText.orEmpty()
    )
}

/**
 * 将逐小时预报缓存转为领域模型，使用预报时间原有偏移量下的小时生成标签。
 *
 * @receiver 逐小时预报缓存记录。
 * @return 逐小时预报领域对象，时间无效时标签为 "--"。
 */
fun HourlyForecastCacheEntity.toDomain(): HourlyForecast = HourlyForecast(
    fxTime = fxTime,
    hourLabel = fxTime.toForecastTime()?.let { "${it.hour}时" } ?: "--",
    temp = temp.toWeatherInt(),
    iconCode = icon,
    condition = WeatherCondition.fromQWeatherIcon(icon),
    text = text,
    humidity = humidity.toWeatherInt(),
    pop = pop.toWeatherInt()
)

/**
 * 将逐小时预报转为可插入的缓存记录，展示标签在读取时重新生成。
 *
 * @receiver 要缓存的逐小时预报。
 * @param cityId 预报所属的城市 ID。
 * @return 使用 SQLite 自增主键的逐小时预报缓存实体。
 */
fun HourlyForecast.toEntity(cityId: String): HourlyForecastCacheEntity = HourlyForecastCacheEntity(
    cityId = cityId,
    fxTime = fxTime,
    temp = temp.toString(),
    icon = iconCode,
    text = text,
    humidity = humidity.toString(),
    pop = pop.toString()
)

/**
 * 将逐日预报缓存转为领域模型，按预报日期生成中文日期标签。
 *
 * @receiver 逐日预报缓存记录。
 * @param today 判断今天和明天的基准日期，默认使用设备本地日期。
 * @return 逐日预报领域对象，日期无效时标签为 "--"。
 */
fun DailyForecastCacheEntity.toDomain(today: LocalDate = LocalDate.now()): DailyForecast =
    DailyForecast(
        fxDate = fxDate,
        dayLabel = fxDate.toDayLabel(today),
        tempMax = tempMax.toWeatherInt(),
        tempMin = tempMin.toWeatherInt(),
        iconDay = iconDay,
        conditionDay = WeatherCondition.fromQWeatherIcon(iconDay),
        textDay = textDay,
        textNight = textNight,
        humidity = humidity.toWeatherInt(),
        sunrise = sunrise,
        sunset = sunset,
        uvIndex = uvIndex.toWeatherInt()
    )

/**
 * 将逐日预报转为可插入的缓存记录，按表结构保存紫外线指数文本。
 *
 * @receiver 要缓存的逐日预报。
 * @param cityId 预报所属的城市 ID。
 * @return 使用 SQLite 自增主键的逐日预报缓存实体。
 */
fun DailyForecast.toEntity(cityId: String): DailyForecastCacheEntity = DailyForecastCacheEntity(
    cityId = cityId,
    fxDate = fxDate,
    tempMax = tempMax.toString(),
    tempMin = tempMin.toString(),
    iconDay = iconDay,
    textDay = textDay,
    textNight = textNight,
    humidity = humidity.toString(),
    sunrise = sunrise,
    sunset = sunset,
    uvIndex = uvIndex.toString()
)

/**
 * 将 AI 建议缓存转换成领域模型，通过模型名恢复规则引擎降级标记。
 *
 * @receiver AI 建议缓存记录。
 * @return 包含生成来源和降级标记的 AI 建议领域对象。
 */
fun AiAdviceCacheEntity.toDomain(): AiAdvice = AiAdvice(
    cityId = cityId,
    preferenceTag = preferenceTag,
    dressing = dressing,
    travel = travel,
    sport = sport,
    summary = summary,
    modelName = modelName,
    isFallback = modelName.isRuleEngine(),
    updatedAt = updatedAt
)

/**
 * 将 AI 建议转换为缓存实体，使用模型名记录规则引擎来源。
 *
 * @receiver 要缓存的 AI 建议。
 * @return AI 建议缓存实体，降级结果使用约定的规则引擎模型名。
 */
fun AiAdvice.toEntity(): AiAdviceCacheEntity = AiAdviceCacheEntity(
    cityId = cityId,
    preferenceTag = preferenceTag,
    dressing = dressing,
    travel = travel,
    sport = sport,
    summary = summary,
    // 表中没有降级标记列，保留已识别的规则引擎名称或补齐接口规定的名称。
    modelName = if (isFallback && !modelName.isRuleEngine()) LOCAL_RULE_ENGINE else modelName,
    updatedAt = updatedAt
)

/**
 * 将城市天气快照组装为仓库对外提供的天气包。
 *
 * @receiver DAO 在同一事务中读取的城市天气快照。
 * @param today 判断逐日预报今天及明天的基准日期，默认使用设备本地日期。
 * @return 两类预报均按时间升序排列的天气聚合领域对象。
 */
fun WeatherCacheSnapshot.toDomain(today: LocalDate = LocalDate.now()): WeatherBundle = WeatherBundle(
    city = city.toDomain(),
    now = now?.toDomain(),
    // Room 关系查询未指定子记录顺序，按预报实际时刻排序，无法解析的时间排在末尾。
    hourly = hourly.sortedBy { it.fxTime.toForecastTime()?.toInstant() ?: Instant.MAX }
        .map { it.toDomain() },
    daily = daily.sortedBy { it.fxDate }.map { it.toDomain(today) },
    alerts = listOfNotNull(now?.toDomainAlert())
)

/**
 * 安全解析天气缓存中的整数原文。
 *
 * @receiver 天气数值文本。
 * @return 解析出的整数，空值、格式错误或溢出时返回 0。
 */
private fun String.toWeatherInt(): Int {
    // 冻结模型的数值字段不可空，使用零兜底保证其余缓存仍可读取。
    return trim().toIntOrNull() ?: 0
}

/**
 * 解析和风天气逐小时预报时间，保留它的时区偏移。
 *
 * @receiver ISO 8601 格式的预报时间原文。
 * @return 含时区偏移的预报时间，字符串无效时为 null。
 */
private fun String.toForecastTime(): OffsetDateTime? = try {
    OffsetDateTime.parse(this)
} catch (_: DateTimeParseException) {
    null
}

/**
 * 根据预报日期和基准日期计算中文展示标签。
 *
 * @receiver ISO 格式的预报日期原文。
 * @param today 用于相对日期比较的基准日期。
 * @return 今天、明天或中文星期，解析失败时为 "--"。
 */
private fun String.toDayLabel(today: LocalDate): String {
    val date = try {
        LocalDate.parse(this)
    } catch (_: DateTimeParseException) {
        return "--"
    }
    return when (date.toEpochDay() - today.toEpochDay()) {
        0L -> "今天"
        1L -> "明天"
        else -> date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.SIMPLIFIED_CHINESE)
    }
}

/**
 * 识别 API 文档及数据库设计中约定的两种规则引擎模型名。
 *
 * @receiver AI 建议缓存的模型来源名称。
 * @return 使用本地规则引擎时为 true。
 */
private fun String.isRuleEngine(): Boolean = this == LOCAL_RULE_ENGINE || this == LOCAL_FALLBACK
