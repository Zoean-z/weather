package com.skywhisper.weather.data.repository

import android.net.Uri
import com.skywhisper.weather.model.LivePhoto

/**
 * 城市实景图片共享仓库契约接口。
 * 真实实现类：PhotoRepositoryImpl（负责人：成员 C）。
 * 注意：本接口文件为冻结契约，严禁私自修改签名。
 */
interface PhotoRepository {
    /** 分页获取指定城市的实景图片列表。 */
    suspend fun getCityPhotos(cityId: String, page: Int = 1, pageSize: Int = 20): Result<List<LivePhoto>>

    /**
     * 上传城市实景图片（兼容 Android 11 Content URI，实现层须先压缩至 1MB 以内）。
     */
    suspend fun uploadPhoto(
        imageUri: Uri,
        cityId: String,
        cityName: String,
        description: String,
        weatherTag: String,
        tempSnapshot: String
    ): Result<LivePhoto>

    /** 点赞或取消点赞，返回最新的 (isLiked, likeCount)。 */
    suspend fun toggleLike(photoId: Long): Result<Pair<Boolean, Int>>

    /** 删除当前用户自己发布的实景图片。 */
    suspend fun deletePhoto(photoId: Long): Result<Unit>
}
