package com.skywhisper.weather.data.remote

import com.google.gson.GsonBuilder
import com.skywhisper.weather.data.remote.dto.backend.AiAdviceDto
import com.skywhisper.weather.data.remote.dto.backend.AiAdviceRequestDto
import com.skywhisper.weather.data.remote.dto.backend.ApiResponseDto
import com.skywhisper.weather.data.remote.dto.backend.AuthDataDto
import com.skywhisper.weather.data.remote.dto.backend.LikeDto
import com.skywhisper.weather.data.remote.dto.backend.LoginRequestDto
import com.skywhisper.weather.data.remote.dto.backend.PhotoDto
import com.skywhisper.weather.data.remote.dto.backend.PhotoPageDto
import com.skywhisper.weather.data.remote.dto.backend.RegisterRequestDto
import java.util.concurrent.TimeUnit
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * 自建 FastAPI 后端网络接口（负责人：成员 C）。
 *
 * 所有需要登录的接口都显式传入 Authorization 头，
 * 这样无需修改成员 A 在 AppContainer 中构建的 OkHttp 拦截器配置。
 */
interface BackendApiService {

    /** 用户注册，成功后直接返回 JWT。 */
    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequestDto): ApiResponseDto<AuthDataDto>

    /** 用户登录。 */
    @POST("auth/login")
    suspend fun login(@Body body: LoginRequestDto): ApiResponseDto<AuthDataDto>

    /** 上传城市实景图片（Multipart）。 */
    @Multipart
    @POST("photos/upload")
    suspend fun uploadPhoto(
        @Header("Authorization") authorization: String,
        @Part file: MultipartBody.Part,
        @Part("city_id") cityId: RequestBody,
        @Part("city_name") cityName: RequestBody,
        @Part("description") description: RequestBody,
        @Part("weather_tag") weatherTag: RequestBody,
        @Part("temp_snapshot") tempSnapshot: RequestBody
    ): ApiResponseDto<PhotoDto>

    /** 按城市分页查询实景图片；游客可不传 Authorization。 */
    @GET("photos")
    suspend fun getPhotos(
        @Header("Authorization") authorization: String?,
        @Query("city_id") cityId: String,
        @Query("page") page: Int,
        @Query("page_size") pageSize: Int
    ): ApiResponseDto<PhotoPageDto>

    /** 点赞或取消点赞。 */
    @POST("photos/{photoId}/like")
    suspend fun toggleLike(
        @Header("Authorization") authorization: String,
        @Path("photoId") photoId: Long
    ): ApiResponseDto<LikeDto>

    /** 删除自己发布的实景图片。 */
    @DELETE("photos/{photoId}")
    suspend fun deletePhoto(
        @Header("Authorization") authorization: String,
        @Path("photoId") photoId: Long
    ): ApiResponseDto<Any?>

    /** 请求 AI 生活建议（大模型失败时后端会自动返回规则引擎结果）。 */
    @POST("ai/advice")
    suspend fun getAiAdvice(@Body body: AiAdviceRequestDto): ApiResponseDto<AiAdviceDto>
}

/**
 * 后端 Retrofit 工厂（负责人：成员 C）。
 *
 * 成员 A 只需在 AppContainer 中调用：
 * `BackendApiFactory.create(BuildConfig.BACKEND_BASE_URL)`。
 * 工厂会自动补全 `/api/v1/` 前缀，并配置 10s 连接 / 20s 读取超时与基础日志。
 */
object BackendApiFactory {

    /**
     * 创建 [BackendApiService] 单例（静态地址重载，保持向后兼容）。
     *
     * @param baseUrl 形如 http://10.0.2.2:8000 的服务根地址
     */
    fun create(baseUrl: String): BackendApiService = create(baseUrlProvider = { baseUrl })

    /**
     * 创建支持动态切换后端地址的 [BackendApiService] 单例。
     *
     * 每次发起网络请求时通过 OkHttp 拦截器实时读取最新配置地址，
     * 方便真机答辩演示时在设置页直接修改电脑局域网 IP 而无需重新打包。
     *
     * @param baseUrlProvider 实时返回服务根地址（如 http://192.168.1.5:8000）的提供器
     */
    fun create(baseUrlProvider: () -> String): BackendApiService {
        val initialRoot = normalizeRootUrl(baseUrlProvider())
        require(initialRoot.isNotBlank()) { "BACKEND_BASE_URL 不能为空" }

        val dynamicHostInterceptor = Interceptor { chain ->
            val original = chain.request()
            val targetRoot = normalizeRootUrl(baseUrlProvider())
            val parsedTarget = targetRoot.toHttpUrlOrNull()
            val updatedRequest = if (parsedTarget != null) {
                val newUrl = original.url.newBuilder()
                    .scheme(parsedTarget.scheme)
                    .host(parsedTarget.host)
                    .port(parsedTarget.port)
                    .build()
                original.newBuilder().url(newUrl).build()
            } else {
                original
            }
            chain.proceed(updatedRequest)
        }

        val loggingInterceptor = HttpLoggingInterceptor().apply {
            // BASIC 只打印请求行与响应码，避免把图片二进制写进 Logcat
            level = HttpLoggingInterceptor.Level.BASIC
        }

        val client = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .addInterceptor(dynamicHostInterceptor)
            .addInterceptor(loggingInterceptor)
            .build()

        return Retrofit.Builder()
            .baseUrl("$initialRoot/api/v1/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create(GsonBuilder().create()))
            .build()
            .create(BackendApiService::class.java)
    }

    /** 规范化后端服务根地址：自动补齐 http:// 前缀并去除末尾斜杠与多余的 /api/v1 后缀。 */
    internal fun normalizeRootUrl(raw: String): String {
        val trimmed = raw.trim().trimEnd('/')
        if (trimmed.isBlank()) return ""
        val withScheme = if (
            trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "http://$trimmed"
        }
        return withScheme.removeSuffix("/api/v1").trimEnd('/')
    }
}
