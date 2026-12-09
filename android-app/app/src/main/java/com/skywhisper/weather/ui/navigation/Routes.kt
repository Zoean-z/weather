package com.skywhisper.weather.ui.navigation

/**
 * 全局导航路由常量定义。
 * 注意：本文件为全组冻结契约，严禁私自修改已有路由名称。
 */
object Routes {
    const val WEATHER = "weather"
    const val COMMUNITY = "community"
    const val AI_ADVICE = "ai_advice"
    const val CITY_MANAGE = "city_manage"
    const val CITY_SEARCH = "city_search"
    const val PHOTO_UPLOAD = "photo_upload/{cityId}/{cityName}"
    const val AUTH = "auth"

    /** 构造实景发布页的完整路由字符串。 */
    fun photoUpload(cityId: String, cityName: String): String =
        "photo_upload/$cityId/$cityName"
}
