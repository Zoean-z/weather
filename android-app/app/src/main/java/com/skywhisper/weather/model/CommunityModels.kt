package com.skywhisper.weather.model

/**
 * 当前登录用户信息领域模型。
 * 注意：本文件为全组冻结契约，严禁私自修改。
 */
data class UserInfo(
    val userId: Long,
    val username: String,
    val nickname: String,
    val accessToken: String
)

/**
 * 城市实景共享照片领域模型。
 *
 * @property imageUrl 完整可访问图片 URL（由 PhotoRepositoryImpl 拼接 BASE_URL 后提供给 UI）
 * @property createdAt 发布时间戳（13位毫秒 ms）
 */
data class LivePhoto(
    val id: Long,
    val cityId: String,
    val cityName: String,
    val imageUrl: String,
    val description: String,
    val weatherTag: String,
    val tempSnapshot: String,
    val authorId: Long,
    val authorNickname: String,
    val likeCount: Int,
    val isLiked: Boolean,
    val createdAt: Long
)
