package com.skywhisper.weather.data.repository

import com.skywhisper.weather.model.AiAdvice
import com.skywhisper.weather.model.WeatherBundle
import kotlinx.coroutines.flow.Flow

/**
 * 大语言模型智能生活建议仓库契约接口。
 * 真实实现类：AiAdviceRepositoryImpl（负责人：成员 C）。
 * 注意：本接口文件为冻结契约，严禁私自修改签名。
 */
interface AiAdviceRepository {
    /** 持续观察指定城市本地缓存的最新 AI 生活建议。 */
    fun observeCachedAdvice(cityId: String): Flow<AiAdvice?>

    /** 根据当前城市天气聚合信息与用户偏好生成最新 AI 生活建议并写入缓存。 */
    suspend fun generateAdvice(bundle: WeatherBundle, preferenceTag: String): Result<AiAdvice>
}
