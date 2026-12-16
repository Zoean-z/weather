package com.skywhisper.weather.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Log
import com.skywhisper.weather.BuildConfig
import com.skywhisper.weather.data.remote.BackendApiFactory
import com.skywhisper.weather.data.remote.BackendApiService
import com.skywhisper.weather.data.remote.dto.backend.PhotoDto
import com.skywhisper.weather.data.remote.dto.backend.requireData
import com.skywhisper.weather.data.remote.dto.backend.requireSuccess
import com.skywhisper.weather.data.remote.dto.backend.runBackendCall
import com.skywhisper.weather.model.LivePhoto
import java.io.ByteArrayOutputStream
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * 城市实景图片仓库实现（负责人：成员 C）。
 *
 * 关键职责：
 * 1. 上传前在 IO 线程读取 Android 11 Content URI，并压缩到 1MB 以内；
 * 2. 把后端返回的相对路径 image_url 拼接为完整可访问 URL；
 * 3. 所有需要登录的接口从 [TokenDataStore] 读取 JWT 并显式加 Authorization 头。
 */
class PhotoRepositoryImpl(
    private val context: Context,
    private val api: BackendApiService,
    private val baseUrlProvider: () -> String = { BuildConfig.BACKEND_BASE_URL }
) : PhotoRepository {

    private val appContext = context.applicationContext
    private val tokenDataStore = TokenDataStore(appContext)

    /** 实时解析当前后端服务根地址（支持设置页动态修改局域网 IP）。 */
    private fun currentBaseUrl(): String =
        BackendApiFactory.normalizeRootUrl(baseUrlProvider())
            .ifBlank { BackendApiFactory.normalizeRootUrl(BuildConfig.BACKEND_BASE_URL) }

    override suspend fun getCityPhotos(
        cityId: String,
        page: Int,
        pageSize: Int
    ): Result<List<LivePhoto>> = runBackendCall {
        require(cityId.isNotBlank()) { "城市 ID 不能为空" }
        require(page >= 1) { "页码必须从 1 开始" }
        require(pageSize in 1..50) { "每页数量需在 1~50 之间" }

        val authorization = tokenDataStore.currentToken()
            ?.takeIf { it.isNotBlank() }
            ?.let { "Bearer $it" }

        val pageData = api.getPhotos(
            authorization = authorization,
            cityId = cityId,
            page = page,
            pageSize = pageSize
        ).requireData()

        pageData.items.map { it.toLivePhoto() }
    }

    override suspend fun uploadPhoto(
        imageUri: Uri,
        cityId: String,
        cityName: String,
        description: String,
        weatherTag: String,
        tempSnapshot: String
    ): Result<LivePhoto> = runBackendCall {
        require(cityId.isNotBlank()) { "城市 ID 不能为空" }
        require(cityName.isNotBlank()) { "城市名称不能为空" }
        require(description.length <= 140) { "实景描述不能超过 140 字" }

        val authorization = requireBearerToken()

        // 图片压缩属于 CPU/IO 密集操作，必须放到 IO 线程，避免阻塞主线程
        val compressedBytes = withContext(Dispatchers.IO) {
            compressImage(appContext, imageUri)
        }

        val filePart = MultipartBody.Part.createFormData(
            "file",
            "live_${System.currentTimeMillis()}.jpg",
            compressedBytes.toRequestBody("image/jpeg".toMediaType())
        )

        val photo = api.uploadPhoto(
            authorization = authorization,
            file = filePart,
            cityId = cityId.asTextPart(),
            cityName = cityName.asTextPart(),
            description = description.asTextPart(),
            weatherTag = weatherTag.asTextPart(),
            tempSnapshot = tempSnapshot.asTextPart()
        ).requireData()

        photo.toLivePhoto()
    }.onFailure { error ->
        Log.e(TAG, "uploadPhoto failed: ${error.message}", error)
    }

    override suspend fun toggleLike(photoId: Long): Result<Pair<Boolean, Int>> = runBackendCall {
        require(photoId > 0) { "图片 ID 不合法" }
        val data = api.toggleLike(requireBearerToken(), photoId).requireData()
        data.isLiked to data.likeCount
    }

    override suspend fun deletePhoto(photoId: Long): Result<Unit> = runBackendCall {
        require(photoId > 0) { "图片 ID 不合法" }
        // 删除接口成功时 data 为 null，因此只校验业务状态码
        api.deletePhoto(requireBearerToken(), photoId).requireSuccess()
        Unit
    }

    /**
     * 读取当前登录 Token；未登录时抛出可直接展示给用户的异常。
     */
    private suspend fun requireBearerToken(): String {
        val token = tokenDataStore.currentToken()?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("请先登录后再操作")
        return "Bearer $token"
    }

    /**
     * 把 DTO 映射为领域模型，并拼接完整图片 URL。
     */
    private fun PhotoDto.toLivePhoto(): LivePhoto {
        val resolvedBaseUrl = currentBaseUrl()
        val fullImageUrl = when {
            imageUrl.startsWith("http://", ignoreCase = true) ||
                imageUrl.startsWith("https://", ignoreCase = true) -> imageUrl

            imageUrl.startsWith("/") -> resolvedBaseUrl + imageUrl
            else -> "$resolvedBaseUrl/$imageUrl"
        }

        return LivePhoto(
            id = id,
            cityId = cityId,
            cityName = cityName,
            imageUrl = fullImageUrl,
            description = description,
            weatherTag = weatherTag,
            tempSnapshot = tempSnapshot,
            authorId = authorId,
            authorNickname = authorNickname,
            likeCount = likeCount,
            isLiked = isLiked,
            createdAt = createdAt
        )
    }

    /**
     * 把字符串包装为 multipart 的 text/plain Part。
     */
    private fun String.asTextPart(): RequestBody =
        toRequestBody("text/plain".toMediaType())

    /**
     * 压缩 Content URI 指向的图片到 1MB 以内。
     *
     * 处理流程：
     * 1. 只读取尺寸计算 inSampleSize，避免大图直接 OOM；
     * 2. 采样解码后按 EXIF 方向旋转；
     * 3. 长边限制到 1920px；
     * 4. JPEG 质量从 85 逐步降低，仍超限则继续缩小分辨率。
     */
    private fun compressImage(
        context: Context,
        uri: Uri,
        maxBytes: Int = 1_000_000
    ): ByteArray {
        val resolver = context.contentResolver

        // 先把 Content URI 完整读入内存，避免部分系统相册返回的流不支持重复读取或边界解码
        val sourceBytes = readImageBytes(context, uri)
        Log.d(TAG, "compress uri=$uri mime=${resolver.getType(uri)} sourceBytes=${sourceBytes.size}")

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(sourceBytes, 0, sourceBytes.size, bounds)

        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw IOException("无法解析所选图片")
        }

        var sampleSize = 1
        val longestSide = maxOf(bounds.outWidth, bounds.outHeight)
        while (longestSide / sampleSize > 1920) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }

        var bitmap = BitmapFactory.decodeByteArray(
            sourceBytes,
            0,
            sourceBytes.size,
            decodeOptions
        ) ?: throw IOException("无法解码所选图片")

        bitmap = applyExifRotation(context, uri, bitmap)
        bitmap = scaleDownIfNeeded(bitmap, 1920)

        var quality = 85
        var output = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, output)

        // 优先通过降低 JPEG 质量压缩
        while (output.size() > maxBytes && quality > 45) {
            quality -= 10
            output = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, output)
        }

        var result = output.toByteArray()

        // 质量已降到 45 仍超限时，继续按比例缩小分辨率
        var scale = 0.85f
        while (result.size > maxBytes && scale >= 0.5f) {
            val scaled = Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true
            )
            val scaledOutput = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 70, scaledOutput)
            result = scaledOutput.toByteArray()
            if (scaled !== bitmap) {
                scaled.recycle()
            }
            scale -= 0.15f
        }

        bitmap.recycle()
        return result
    }

    /**
     * 读取 Content URI 的全部字节。
     *
     * @param context 用于访问 ContentResolver 的上下文
     * @param uri 相册或拍照返回的 Content URI
     * @param maxSourceBytes 读取上限，防止异常文件导致内存占用过高
     * @return 图片原始字节
     */
    private fun readImageBytes(
        context: Context,
        uri: Uri,
        maxSourceBytes: Int = 40 * 1024 * 1024
    ): ByteArray {
        val resolver = context.contentResolver
        val input = resolver.openInputStream(uri)
            ?: throw IOException("无法打开所选图片")
        return input.use { stream ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(8 * 1024)
            var total = 0
            while (true) {
                val read = stream.read(buffer)
                if (read < 0) break
                total += read
                if (total > maxSourceBytes) {
                    throw IOException("图片文件过大，请选择 40MB 以内的图片")
                }
                output.write(buffer, 0, read)
            }
            output.toByteArray()
        }
    }

    /**
     * 根据 EXIF 方向信息旋转/翻转 Bitmap，保证竖拍照片不会躺倒。
     */
    private fun applyExifRotation(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
        val orientation = try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }

            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }

            else -> return bitmap
        }

        return try {
            val rotated = Bitmap.createBitmap(
                bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true
            )
            if (rotated !== bitmap) {
                bitmap.recycle()
            }
            rotated
        } catch (_: OutOfMemoryError) {
            bitmap
        }
    }

    /**
     * 若长边超过 [maxDimension]，等比例缩小。
     */
    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val longestSide = maxOf(bitmap.width, bitmap.height)
        if (longestSide <= maxDimension) {
            return bitmap
        }
        val ratio = maxDimension.toFloat() / longestSide
        val scaled = Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * ratio).toInt().coerceAtLeast(1),
            (bitmap.height * ratio).toInt().coerceAtLeast(1),
            true
        )
        if (scaled !== bitmap) {
            bitmap.recycle()
        }
        return scaled
    }

    private companion object {
        const val TAG = "PhotoRepositoryImpl"
    }
}
