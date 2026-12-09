package com.skywhisper.weather.model

/**
 * 实时天气领域模型。
 * 注意：本文件为全组冻结契约，严禁私自修改。
 */
data class WeatherNow(
    val cityId: String,
    val temp: Int,                      // 当前温度 (℃)
    val feelsLike: Int,                 // 体感温度 (℃)
    val iconCode: String,               // 原始图标编码，如 "100"
    val condition: WeatherCondition,    // 统一天气视觉分类
    val text: String,                   // 天气现象描述，如 "晴"
    val windDir: String,                // 风向，如 "西北风"
    val windScale: String,              // 风力等级，如 "3"
    val humidity: Int,                  // 相对湿度 (%)
    val precip: Double,                 // 降水量 (mm)
    val pressure: Int,                  // 大气压强 (hPa)
    val vis: Int,                       // 能见度 (km)
    val aqi: Int? = null,               // 空气质量指数（可空）
    val aqiCategory: String? = null,    // 空气质量等级，如 "优"
    val obsTime: String,                // 气象站观测时间
    val updatedAt: Long                 // 本地写入时间戳 (13位毫秒 ms)
)

/**
 * 逐小时天气预报领域模型（驱动 24 小时温度/湿度趋势图）。
 */
data class HourlyForecast(
    val fxTime: String,                 // ISO8601 时间字符串
    val hourLabel: String,              // 展示标签，如 "14时"
    val temp: Int,                      // 温度 (℃)
    val iconCode: String,               // 图标编码
    val condition: WeatherCondition,    // 天气分类
    val text: String,                   // 天气文字
    val humidity: Int,                  // 湿度 (%)
    val pop: Int                        // 降水概率 (%)
)

/**
 * 逐日天气预报领域模型（驱动 7 天温度趋势与日出日落组件）。
 */
data class DailyForecast(
    val fxDate: String,                 // 预报日期 "YYYY-MM-DD"
    val dayLabel: String,               // 展示标签，如 "今天" / "明天" / "周四"
    val tempMax: Int,                   // 最高温度 (℃)
    val tempMin: Int,                   // 最低温度 (℃)
    val iconDay: String,                // 白天图标编码
    val conditionDay: WeatherCondition, // 白天天气分类
    val textDay: String,                // 白天天气文字
    val textNight: String,              // 夜间天气文字
    val humidity: Int,                  // 相对湿度 (%)
    val sunrise: String,                // 日出时间 "07:24"
    val sunset: String,                 // 日落时间 "16:49"
    val uvIndex: Int                    // 紫外线强度指数
)

/**
 * 极端天气灾害预警领域模型。
 */
data class WeatherAlert(
    val title: String,                  // 预警标题
    val level: String,                  // 蓝色 / 黄色 / 橙色 / 红色
    val typeName: String,               // 预警类型，如 "大风" / "暴雨"
    val text: String                    // 预警详情正文
)

/**
 * 单城市完整天气聚合对象，供主天气页一次性订阅与渲染。
 */
data class WeatherBundle(
    val city: City,
    val now: WeatherNow?,
    val hourly: List<HourlyForecast> = emptyList(),
    val daily: List<DailyForecast> = emptyList(),
    val alerts: List<WeatherAlert> = emptyList()
)
