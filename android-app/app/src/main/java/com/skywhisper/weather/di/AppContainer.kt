package com.skywhisper.weather.di

import android.content.Context
import com.skywhisper.weather.data.mock.MockAiAdviceRepository
import com.skywhisper.weather.data.mock.MockAuthRepository
import com.skywhisper.weather.data.mock.MockCityRepository
import com.skywhisper.weather.data.mock.MockPhotoRepository
import com.skywhisper.weather.data.mock.MockWeatherRepository
import com.skywhisper.weather.data.repository.AiAdviceRepository
import com.skywhisper.weather.data.repository.AuthRepository
import com.skywhisper.weather.data.repository.CityRepository
import com.skywhisper.weather.data.repository.PhotoRepository
import com.skywhisper.weather.data.repository.WeatherRepository

/**
 * 全局轻量级依赖注入容器（负责人：成员 A）。
 *
 * 当前默认注入 Mock 实现以便前端与 UI 独立开发。
 * 当成员 B（Room + 和风天气）与成员 C（后端 + 实景 + AI）分支合入 main 后，
 * 仅需在此处将对应仓库替换为真实 Impl 实现，即可完成全链路联调。
 */
class AppContainer(private val appContext: Context) {

    // TODO(联调切换 - 成员 B): 替换为 CityRepositoryImpl(database.cityDao(), weatherApiService)
    val cityRepository: CityRepository by lazy {
        MockCityRepository()
    }

    // TODO(联调切换 - 成员 B): 替换为 WeatherRepositoryImpl(database, weatherApiService)
    val weatherRepository: WeatherRepository by lazy {
        MockWeatherRepository(cityRepository)
    }

    // TODO(联调切换 - 成员 C): 替换为 AuthRepositoryImpl(backendApiService, tokenDataStore)
    val authRepository: AuthRepository by lazy {
        MockAuthRepository()
    }

    // TODO(联调切换 - 成员 C): 替换为 PhotoRepositoryImpl(appContext, backendApiService)
    val photoRepository: PhotoRepository by lazy {
        MockPhotoRepository()
    }

    // TODO(联调切换 - 成员 C): 替换为 AiAdviceRepositoryImpl(backendApiService, database.aiAdviceDao())
    val aiAdviceRepository: AiAdviceRepository by lazy {
        MockAiAdviceRepository()
    }
}
