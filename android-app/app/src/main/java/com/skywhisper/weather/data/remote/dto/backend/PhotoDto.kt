package com.skywhisper.weather.data.remote.dto.backend

import com.google.gson.annotations.SerializedName

/**
 * 单张城市实景图片 DTO，对应后端 /api/v1/photos 返回的 item。
 *
 * imageUrl 为服务端相对路径（如 /uploads/xxx.jpg），
 * 由 PhotoRepositoryImpl 统一拼接 BuildConfig.BACKEND_BASE_URL 后再交给 UI。
 */
data class PhotoDto(
    val id: Long,
    @SerializedName("city_id")
    val cityId: String,
    @SerializedName("city_name")
    val cityName: String,
    @SerializedName("image_url")
    val imageUrl: String,
    val description: String,
    @SerializedName("weather_tag")
    val weatherTag: String,
    @SerializedName("temp_snapshot")
    val tempSnapshot: String,
    @SerializedName("author_id")
    val authorId: Long,
    @SerializedName("author_nickname")
    val authorNickname: String,
    @SerializedName("like_count")
    val likeCount: Int,
    @SerializedName("is_liked")
    val isLiked: Boolean,
    @SerializedName("created_at")
    val createdAt: Long
)

/**
 * 实景图片分页结果 DTO。
 */
data class PhotoPageDto(
    val total: Int,
    val page: Int,
    @SerializedName("page_size")
    val pageSize: Int,
    val items: List<PhotoDto>
)

/**
 * 点赞/取消点赞结果 DTO。
 */
data class LikeDto(
    @SerializedName("photo_id")
    val photoId: Long,
    @SerializedName("is_liked")
    val isLiked: Boolean,
    @SerializedName("like_count")
    val likeCount: Int
)
