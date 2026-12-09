package com.skywhisper.weather.model

/**
 * 统一天气视觉分类枚举，用于驱动动态背景主题、粒子动画与天气图标展示。
 * 注意：本文件为全组冻结契约，严禁私自修改。
 */
enum class WeatherCondition {
    SUNNY,          // 晴（白天）
    CLEAR_NIGHT,    // 晴（夜间）
    CLOUDY,         // 多云 / 少云
    OVERCAST,       // 阴
    RAINY,          // 小雨 / 中雨 / 大雨 / 暴雨 / 阵雨
    THUNDERSTORM,   // 雷阵雨
    SNOWY,          // 小雪 / 中雪 / 大雪 / 雨夹雪
    FOGGY;          // 雾 / 霾 / 沙尘

    companion object {
        /**
         * 将和风天气 icon 编码（如 "100", "305"）映射为统一天气状态枚举。
         *
         * @param iconCode 和风天气接口返回的图标字符串编码
         * @return 对应的 [WeatherCondition] 视觉分类
         */
        fun fromQWeatherIcon(iconCode: String): WeatherCondition = when (iconCode) {
            "100" -> SUNNY
            "150" -> CLEAR_NIGHT
            "101", "102", "103", "151", "152", "153" -> CLOUDY
            "104" -> OVERCAST
            "302", "303", "304" -> THUNDERSTORM
            in listOf(
                "300", "301", "305", "306", "307", "308", "309",
                "310", "311", "312", "313", "314", "315", "316",
                "317", "318", "350", "351", "399"
            ) -> RAINY
            in listOf(
                "400", "401", "402", "403", "404", "405", "406",
                "407", "408", "409", "410", "456", "457", "499"
            ) -> SNOWY
            in listOf(
                "500", "501", "502", "503", "504", "507", "508",
                "509", "510", "511", "512", "513", "514", "515"
            ) -> FOGGY
            else -> CLOUDY
        }
    }
}
