package com.skywhisper.weather.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.skywhisper.weather.data.local.entity.AiAdviceCacheEntity
import kotlinx.coroutines.flow.Flow

/**
 * 读取、更新及清除指定城市的最新 AI 生活建议缓存。
 */
@Dao
interface AiAdviceDao {
    /**
     * 持续观察指定城市最近生成的 AI 建议。
     *
     * @param cityId 要观察的城市 ID。
     * @return AI 建议数据流，暂无缓存时发出 null。
     */
    @Query("SELECT * FROM ai_advice_cache WHERE city_id = :cityId")
    fun observeByCityId(cityId: String): Flow<AiAdviceCacheEntity?>

    /**
     * 查询指定城市最近生成的 AI 建议。
     *
     * @param cityId 要查询的城市 ID。
     * @return 最新的 AI 建议，无缓存时为 null。
     */
    @Query("SELECT * FROM ai_advice_cache WHERE city_id = :cityId")
    suspend fun getByCityId(cityId: String): AiAdviceCacheEntity?

    /**
     * 写入最新的 AI 建议，已有记录时按城市主键更新。
     *
     * @param advice 要写入的建议，所属城市必须已保存。
     * @return 完成后返回 Unit。
     */
    @Upsert
    suspend fun upsert(advice: AiAdviceCacheEntity)

    /**
     * 删除指定城市的 AI 建议缓存。
     *
     * @param cityId 要清除建议缓存的城市 ID。
     * @return 删除的缓存行数，无缓存时为 0。
     */
    @Query("DELETE FROM ai_advice_cache WHERE city_id = :cityId")
    suspend fun deleteByCityId(cityId: String): Int
}
