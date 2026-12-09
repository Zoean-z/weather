package com.skywhisper.weather.data.repository

import com.skywhisper.weather.model.City
import kotlinx.coroutines.flow.Flow

/**
 * 城市管理仓库契约接口。
 * 真实实现类：CityRepositoryImpl（负责人：成员 B）。
 * 注意：本接口文件为冻结契约，严禁私自修改签名。
 */
interface CityRepository {
    /** 持续观察本地已关注的全部城市（按 sortOrder 升序）。 */
    fun observeSavedCities(): Flow<List<City>>

    /** 根据关键词向远端搜索城市列表。 */
    suspend fun searchCities(query: String): Result<List<City>>

    /** 添加城市到本地 SQLite，已存在则忽略；若为首个城市自动设为默认。 */
    suspend fun addCity(city: City)

    /** 删除指定城市并级联清理其天气缓存。 */
    suspend fun deleteCity(cityId: String)

    /** 将指定城市设为默认首页城市。 */
    suspend fun setDefaultCity(cityId: String)
}
