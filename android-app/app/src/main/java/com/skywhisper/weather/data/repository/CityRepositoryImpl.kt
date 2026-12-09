package com.skywhisper.weather.data.repository

import com.skywhisper.weather.data.local.dao.CityDao
import com.skywhisper.weather.data.local.mapper.toDomain
import com.skywhisper.weather.data.local.mapper.toEntity
import com.skywhisper.weather.data.remote.WeatherApiService
import com.skywhisper.weather.data.remote.dto.weather.toDomain
import com.skywhisper.weather.model.City
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * 管理 Room 中的关注城市，并通过和风 Geo 接口查询可添加的城市。
 *
 * @property cityDao 负责关注城市的查询和写入。
 * @property weatherApiService 提供远程城市搜索。
 */
class CityRepositoryImpl(
    private val cityDao: CityDao,
    private val weatherApiService: WeatherApiService
) : CityRepository {
    /**
     * 持续观察已关注的城市，保留 DAO 的排序。
     *
     * @return 按 sortOrder 升序排列的城市领域模型列表数据流。
     */
    override fun observeSavedCities(): Flow<List<City>> =
        cityDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    /**
     * 按名称、拼音等关键词搜索城市。
     *
     * @param query 搜索关键词，首尾空白会被移除。
     * @return 成功时返回城市列表，失败时返回含中文提示的异常。空白关键词返回空列表。
     */
    override suspend fun searchCities(query: String): Result<List<City>> {
        val keyword = query.trim()
        if (keyword.isEmpty()) return Result.success(emptyList())

        return withContext(Dispatchers.IO) {
            try {
                // DTO 映射统一校验业务状态码和位置数据，有效的空列表仍是成功结果。
                val cities = weatherApiService.searchCities(keyword).toDomain()
                    ?: return@withContext Result.failure(
                        IllegalStateException("城市查询服务暂不可用，请稍后重试")
                    )
                Result.success(cities)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: IOException) {
                Result.failure(IllegalStateException("城市搜索失败，请检查网络连接后重试", exception))
            } catch (exception: Exception) {
                Result.failure(IllegalStateException("城市搜索失败，请稍后重试", exception))
            }
        }
    }

    /**
     * 添加关注城市，由 DAO 忽略重复项并自动设置首个默认城市。
     *
     * @param city 要保存的城市。
     * @return 操作完成后返回 Unit。
     */
    override suspend fun addCity(city: City) {
        cityDao.insert(city.toEntity())
    }

    /**
     * 删除关注城市，关联缓存由数据库外键级联删除。
     *
     * @param cityId 要删除的城市 ID。
     * @return 操作完成后返回 Unit。
     */
    override suspend fun deleteCity(cityId: String) {
        cityDao.deleteById(cityId)
    }

    /**
     * 通过 DAO 将指定城市设为唯一的默认首页城市。
     *
     * @param cityId 要设为默认的城市 ID。
     * @return 操作完成后返回 Unit。
     */
    override suspend fun setDefaultCity(cityId: String) {
        cityDao.setDefault(cityId)
    }
}
