package com.skywhisper.weather.data.remote

import com.skywhisper.weather.BuildConfig
import com.skywhisper.weather.data.remote.dto.weather.AirNowResponse
import com.skywhisper.weather.data.remote.dto.weather.CityLookupResponse
import com.skywhisper.weather.data.remote.dto.weather.DailyResponse
import com.skywhisper.weather.data.remote.dto.weather.HourlyResponse
import com.skywhisper.weather.data.remote.dto.weather.WarningResponse
import com.skywhisper.weather.data.remote.dto.weather.WeatherNowResponse
import java.util.Locale
import java.util.concurrent.TimeUnit
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * 和风天气与 GeoAPI 的统一调用入口，由 [WeatherApiFactory] 装配两个 Retrofit 接口。
 */
interface WeatherApiService : QWeatherEndpoints, QWeatherGeoEndpoints

/**
 * 绑定天气 Host 的 Retrofit 接口，提供天气、空气质量和预警查询。
 * HTTP 失败由 Retrofit 抛出异常，v7 天气响应另外带有业务状态码。
 */
interface QWeatherEndpoints {
    /**
     * 查询指定城市的实时天气。
     *
     * @param cityId 和风天气城市 ID。
     * @param lang 响应语言，默认中文。
     * @return 含业务状态码和实况数据的响应。
     */
    @GET("v7/weather/now")
    suspend fun getWeatherNow(
        @Query("location") cityId: String,
        @Query("lang") lang: String = "zh"
    ): WeatherNowResponse

    /**
     * 查询指定城市未来 24 小时的逐小时预报。
     *
     * @param cityId 和风天气城市 ID。
     * @param lang 响应语言，默认中文。
     * @return 含业务状态码和逐小时预报列表的响应。
     */
    @GET("v7/weather/24h")
    suspend fun getHourlyForecast(
        @Query("location") cityId: String,
        @Query("lang") lang: String = "zh"
    ): HourlyResponse

    /**
     * 查询指定城市未来 7 天的逐日预报。
     *
     * @param cityId 和风天气城市 ID。
     * @param lang 响应语言，默认中文。
     * @return 含业务状态码和逐日预报列表的响应。
     */
    @GET("v7/weather/7d")
    suspend fun getDailyForecast(
        @Query("location") cityId: String,
        @Query("lang") lang: String = "zh"
    ): DailyResponse

    /**
     * 按经纬度查询实时空气质量。
     *
     * @param latitude 纬度，最多两位小数。
     * @param longitude 经度，最多两位小数。
     * @param lang 响应语言，默认中文。
     * @return 查询地点的空气质量指数列表。
     */
    @GET("airquality/v1/current/{latitude}/{longitude}")
    suspend fun getAirNow(
        @Path("latitude") latitude: String,
        @Path("longitude") longitude: String,
        @Query("lang") lang: String = "zh"
    ): AirNowResponse

    /**
     * 按经纬度查询当前生效的天气预警。
     *
     * @param latitude 纬度，最多两位小数。
     * @param longitude 经度，最多两位小数。
     * @param lang 响应语言，默认中文。
     * @return 查询地点的预警列表及无预警标记。
     */
    @GET("weatheralert/v1/current/{latitude}/{longitude}")
    suspend fun getWarnings(
        @Path("latitude") latitude: String,
        @Path("longitude") longitude: String,
        @Query("lang") lang: String = "zh"
    ): WarningResponse
}

/**
 * 将已保存的经度或纬度转为新版和风接口的路径参数。
 *
 * @receiver 以十进制度表示的坐标。
 * @return 使用小数点分隔且保留两位小数的坐标文本。
 */
internal fun Double.toQWeatherCoordinate(): String = String.format(Locale.ROOT, "%.2f", this)

/**
 * 绑定 Geo Host 的 Retrofit 接口，提供城市名称、拼音和坐标搜索。
 */
interface QWeatherGeoEndpoints {
    /**
     * 搜索城市，默认返回中国范围内至多 10 条中文结果。
     *
     * @param location 城市名、拼音、城市 ID 或以逗号分隔的经纬度（经度在前）。
     * @param range 搜索范围的国家或地区代码，默认 cn。
     * @param number 返回条数，允许 1 至 20，默认 10。
     * @param lang 响应语言，默认 zh。
     * @return 含业务状态码和匹配位置列表的响应。
     */
    @GET("v2/city/lookup")
    suspend fun searchCities(
        @Query("location") location: String,
        @Query("range") range: String = "cn",
        @Query("number") number: Int = 10,
        @Query("lang") lang: String = "zh"
    ): CityLookupResponse
}

/**
 * 从 BuildConfig 读取和风配置，复用 HTTP 客户端并按各自的 Host 装配接口。
 */
object WeatherApiFactory {
    private val service: WeatherApiService by lazy {
        val client = buildClient(BuildConfig.QWEATHER_API_KEY, BuildConfig.DEBUG)
        val weatherUrl = httpsBaseUrl(BuildConfig.QWEATHER_API_HOST)
        val geoHostUrl = httpsBaseUrl(BuildConfig.QWEATHER_GEO_HOST)
        // 和风专属域名使用 /geo/v2，原 Geo 专用域名直接从 /v2 开始。
        val geoUrl = if (geoHostUrl.host.endsWith(".qweatherapi.com")) {
            geoHostUrl.newBuilder().addPathSegments("geo/").build()
        } else {
            geoHostUrl
        }

        val weather = buildRetrofit(weatherUrl, client).create(QWeatherEndpoints::class.java)
        val geo = buildRetrofit(geoUrl, client).create(QWeatherGeoEndpoints::class.java)
        // 统一入口把调用委派给各自的 Retrofit 代理，保留各自的基址。
        object : WeatherApiService, QWeatherEndpoints by weather, QWeatherGeoEndpoints by geo {}
    }

    /**
     * 获取可在 AppContainer 中注入的和风服务。
     *
     * @return 当前进程共享的天气与城市搜索服务。
     */
    fun create(): WeatherApiService = service

    /**
     * 构建同时服务于天气和 Geo 的鉴权客户端。
     *
     * @param apiKey 由构建配置注入的 API Key。
     * @param debug 是否启用脱敏后的基本请求日志。
     * @return 配有查询参数鉴权的 OkHttp 客户端。
     */
    private fun buildClient(apiKey: String, debug: Boolean): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request()
                // 同时附带 X-QW-Api-Key 请求头与 key 查询参数，兼容和风新版专属域名与旧版开发域名。
                val url = request.url.newBuilder().setQueryParameter("key", apiKey).build()
                val authed = request.newBuilder()
                    .url(url)
                    .header("X-QW-Api-Key", apiKey)
                    .build()
                chain.proceed(authed)
            }
        if (debug) {
            // BASIC 的请求和响应行都可能包含完整 URL，输出前统一隐藏查询参数中的密钥。
            val keyInUrl = Regex("([?&]key=)[^&\\s]*")
            val logging = HttpLoggingInterceptor { message ->
                val sanitized = keyInUrl.replace(message) { "${it.groupValues[1]}<redacted>" }
                HttpLoggingInterceptor.Logger.DEFAULT.log(sanitized)
            }
            logging.level = HttpLoggingInterceptor.Level.BASIC
            builder.addInterceptor(logging)
        }
        return builder.build()
    }

    /**
     * 将构建配置中的域名转换为 HTTPS 基址。
     *
     * @param host 形如 devapi.qweather.com 的裸域名。
     * @return 带末尾斜杠的 HTTPS 基址。
     */
    private fun httpsBaseUrl(host: String): HttpUrl {
        val cleanHost = host.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .trimEnd('/')
        return HttpUrl.Builder().scheme("https").host(cleanHost).build()
    }

    /**
     * 将指定的基址绑定到一个 Retrofit 实例。
     *
     * @param baseUrl 天气或 Geo 服务的 HTTPS 基址。
     * @param client 两个服务共享的 HTTP 客户端。
     * @return 使用 Gson 解析响应的 Retrofit 实例。
     */
    private fun buildRetrofit(baseUrl: HttpUrl, client: OkHttpClient): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
}
