package com.skywhisper.weather.data.repository

import com.skywhisper.weather.model.WeatherBundle
import kotlinx.coroutines.flow.Flow

/**
 * 天气查询与离线缓存仓库契约接口。
 * 真实实现类：WeatherRepositoryImpl（负责人：成员 B）。
 * 注意：本接口文件为冻结契约，严禁私自修改签名。
 */
interface WeatherRepository {
    /** 持续观察指定城市的本地缓存天气聚合数据（Room Flow 驱动）。 */
    fun observeWeather(cityId: String): Flow<WeatherBundle?>

    /**
     * 发起网络请求刷新指定城市天气并写入本地 Room 数据库。
     *
     * @param cityId 目标城市 ID
     * @param forceRefresh 为 true 时忽略 30 分钟缓存有效期强制刷新
     * @return 成功返回 [Result.success]，断网或异常返回 [Result.failure] 且保留本地旧缓存
     */
    suspend fun refreshWeather(cityId: String, forceRefresh: Boolean = false): Result<Unit>
}
