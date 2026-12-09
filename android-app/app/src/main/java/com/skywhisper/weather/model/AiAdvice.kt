package com.skywhisper.weather.model

/**
 * 基于大语言模型的智能生活建议领域模型。
 * 注意：本文件为全组冻结契约，严禁私自修改。
 *
 * @property updatedAt 生成时间戳（13位毫秒 ms）
 */
data class AiAdvice(
    val cityId: String,
    val preferenceTag: String,
    val dressing: String,
    val travel: String,
    val sport: String,
    val summary: String,
    val modelName: String,
    val isFallback: Boolean,
    val updatedAt: Long
)
