package com.skywhisper.weather.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

/**
 * 某个关注城市最近一次生成的 AI 生活建议。
 *
 * @property cityId 所属城市 ID，同时作为主键和外键。
 * @property preferenceTag 生成建议时所用的用户偏好标签。
 * @property dressing 穿衣建议。
 * @property travel 出行建议。
 * @property sport 运动建议。
 * @property summary 一句话提示。
 * @property modelName 建议来源的模型名或本地规则引擎标记。
 * @property updatedAt 建议生成时间，使用 Unix 毫秒时间戳。
 */
@Entity(
    tableName = "ai_advice_cache",
    foreignKeys = [
        ForeignKey(
            entity = SavedCityEntity::class,
            parentColumns = ["city_id"],
            childColumns = ["city_id"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class AiAdviceCacheEntity(
    @PrimaryKey @ColumnInfo(name = "city_id") val cityId: String,
    @ColumnInfo(name = "preference_tag") val preferenceTag: String,
    val dressing: String,
    val travel: String,
    val sport: String,
    val summary: String,
    @ColumnInfo(name = "model_name") val modelName: String,
    @ColumnInfo(name = "updated_at") val updatedAt: Long
)
