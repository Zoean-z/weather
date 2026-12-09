package com.skywhisper.weather.di

import android.content.Context
import com.skywhisper.weather.BuildConfig
import com.skywhisper.weather.data.local.AppDatabase
import com.skywhisper.weather.data.mock.MockAiAdviceRepository
import com.skywhisper.weather.data.mock.MockAuthRepository
import com.skywhisper.weather.data.mock.MockCityRepository
import com.skywhisper.weather.data.mock.MockPhotoRepository
import com.skywhisper.weather.data.mock.MockWeatherRepository
import com.skywhisper.weather.data.remote.WeatherApiFactory
import com.skywhisper.weather.data.remote.WeatherApiService
import com.skywhisper.weather.data.repository.AiAdviceRepository
import com.skywhisper.weather.data.repository.AuthRepository
import com.skywhisper.weather.data.repository.CityRepository
import com.skywhisper.weather.data.repository.CityRepositoryImpl
import com.skywhisper.weather.data.repository.PhotoRepository
import com.skywhisper.weather.data.repository.WeatherRepository
import com.skywhisper.weather.data.repository.WeatherRepositoryImpl
import com.skywhisper.weather.model.City
import kotlinx.coroutines.flow.first

/**
 * 全局轻量级依赖注入容器（负责人：成员 A）。
 *
 * 已完成成员 A + 成员 B 联调装配：
 * - 当 local.properties 中配置了有效的 QWEATHER_API_KEY 时，自动启用真实 Room 数据库与和风天气 API；
 * - 未配置 Key 时自动平滑回退为 Mock 仓库，保证开箱即用不白屏。
 */
class AppContainer(private val appContext: Context) {

    /** 是否已配置有效和风天气 API Key（决定启用真实网络+Room 或 Mock 预览）。 */
    val isUsingRealWeatherApi: Boolean =
        BuildConfig.QWEATHER_API_KEY.isNotBlank() &&
            BuildConfig.QWEATHER_API_KEY != "你的和风天气API_KEY"

    /** 本地 Room 数据库单例（SQLite 离线存储）。 */
    val database: AppDatabase by lazy {
        AppDatabase.getInstance(appContext)
    }

    /** 和风天气与 Geo 搜索网络服务单例。 */
    val weatherApiService: WeatherApiService by lazy {
        WeatherApiFactory.create()
    }

    val cityRepository: CityRepository by lazy {
        if (isUsingRealWeatherApi) {
            CityRepositoryImpl(database.cityDao(), weatherApiService)
        } else {
            MockCityRepository()
        }
    }

    val weatherRepository: WeatherRepository by lazy {
        if (isUsingRealWeatherApi) {
            WeatherRepositoryImpl(database, weatherApiService)
        } else {
            MockWeatherRepository(cityRepository)
        }
    }

    // TODO(联调切换 - 成员 C 合入后替换): AuthRepositoryImpl(backendApiService, tokenDataStore)
    val authRepository: AuthRepository by lazy {
        MockAuthRepository()
    }

    // TODO(联调切换 - 成员 C 合入后替换): PhotoRepositoryImpl(appContext, backendApiService)
    val photoRepository: PhotoRepository by lazy {
        MockPhotoRepository()
    }

    // TODO(联调切换 - 成员 C 合入后替换): AiAdviceRepositoryImpl(backendApiService, database.aiAdviceDao())
    val aiAdviceRepository: AiAdviceRepository by lazy {
        MockAiAdviceRepository()
    }

    /**
     * 首次安装启用真实 Room 数据库时，若关注城市表为空则自动预置默认城市“北京”，
     * 避免冷启动出现空屏，同时立刻触发首次实时天气拉取与本地缓存。
     */
    suspend fun seedDefaultCityIfEmpty() {
        if (!isUsingRealWeatherApi) return
        val existing = cityRepository.observeSavedCities().first()
        if (existing.isEmpty()) {
            val beijing = City(
                cityId = "101010100",
                name = "北京",
                adm1 = "北京市",
                adm2 = "北京",
                lat = 39.90499,
                lon = 116.40529,
                isDefault = true,
                sortOrder = 0
            )
            cityRepository.addCity(beijing)
            weatherRepository.refreshWeather(beijing.cityId, forceRefresh = true)
        }
    }
}
