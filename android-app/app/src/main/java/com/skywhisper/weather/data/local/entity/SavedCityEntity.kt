package com.skywhisper.weather.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 用户关注的城市，也是该城市各类缓存的父记录。
 *
 * @property cityId 和风天气城市唯一 ID。
 * @property cityName 城市或区县名称。
 * @property adm1 一级行政区名称。
 * @property adm2 二级行政区名称。
 * @property lat 纬度。
 * @property lon 经度。
 * @property isDefault 是否为默认首页城市。
 * @property sortOrder 城市列表的排序序号。
 * @property createdAt 添加时间，使用 Unix 毫秒时间戳。
 */
@Entity(tableName = "saved_cities")
data class SavedCityEntity(
    @PrimaryKey @ColumnInfo(name = "city_id") val cityId: String,
    @ColumnInfo(name = "city_name") val cityName: String,
    val adm1: String,
    val adm2: String,
    val lat: Double,
    val lon: Double,
    @ColumnInfo(name = "is_default", defaultValue = "0") val isDefault: Boolean = false,
    @ColumnInfo(name = "sort_order", defaultValue = "0") val sortOrder: Int = 0,
    @ColumnInfo(name = "created_at") val createdAt: Long
)
