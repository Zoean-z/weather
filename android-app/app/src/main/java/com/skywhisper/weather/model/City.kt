package com.skywhisper.weather.model

/**
 * 城市基础信息领域模型（用于城市搜索结果与用户已关注城市列表）。
 * 注意：本文件为全组冻结契约，严禁私自修改。
 *
 * @property cityId 和风天气城市唯一 ID（如 "101010100"）
 * @property name 城市或区县名称（如 "北京"）
 * @property adm1 一级行政区（如 "北京市"）
 * @property adm2 二级行政区（如 "北京"）
 * @property lat 纬度
 * @property lon 经度
 * @property isDefault 是否为默认首页城市
 * @property sortOrder 列表排序序号（升序展示）
 */
data class City(
    val cityId: String,
    val name: String,
    val adm1: String,
    val adm2: String,
    val lat: Double,
    val lon: Double,
    val isDefault: Boolean = false,
    val sortOrder: Int = 0
)
