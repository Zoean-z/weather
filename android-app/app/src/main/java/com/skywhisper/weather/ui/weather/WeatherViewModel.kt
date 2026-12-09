package com.skywhisper.weather.ui.weather

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.skywhisper.weather.data.repository.AiAdviceRepository
import com.skywhisper.weather.data.repository.CityRepository
import com.skywhisper.weather.data.repository.WeatherRepository
import com.skywhisper.weather.model.AiAdvice
import com.skywhisper.weather.model.City
import com.skywhisper.weather.model.WeatherBundle
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 主天气页不可变 UI 状态模型（单向数据流 UDF）。
 */
data class WeatherUiState(
    val cities: List<City> = emptyList(),
    val bundles: Map<String, WeatherBundle> = emptyMap(),
    val adviceMap: Map<String, AiAdvice> = emptyMap(),
    val isRefreshing: Boolean = false,
    val isOffline: Boolean = false,
    val statusMessage: String? = null
)

/**
 * 天气首页 ViewModel（负责人：成员 A）。
 *
 * 对应课程设计固定答辩问题数据流末端：
 * 订阅 [CityRepository] 与 [WeatherRepository] 暴露的 Room Flow，
 * 聚合所有已关注城市的天气包并更新 [uiState]，驱动 Jetpack Compose 自动重组渲染。
 */
@OptIn(ExperimentalCoroutinesApi::class)
class WeatherViewModel(
    private val cityRepository: CityRepository,
    private val weatherRepository: WeatherRepository,
    private val aiAdviceRepository: AiAdviceRepository
) : ViewModel() {

    private val refreshState = MutableStateFlow(RefreshMeta())

    private data class RefreshMeta(
        val isRefreshing: Boolean = false,
        val isOffline: Boolean = false,
        val statusMessage: String? = null
    )

    // 动态聚合所有已保存城市的 WeatherBundle Flow
    private val bundlesFlow = cityRepository.observeSavedCities().flatMapLatest { cities ->
        if (cities.isEmpty()) {
            flowOf(emptyMap())
        } else {
            val flows = cities.map { city -> weatherRepository.observeWeather(city.cityId) }
            combine(flows) { results ->
                cities.mapIndexedNotNull { index, city ->
                    results[index]?.let { city.cityId to it }
                }.toMap()
            }
        }
    }

    // 动态聚合各城市已缓存的 AI 生活建议（用于主屏一句话提示胶囊）
    private val adviceFlow = cityRepository.observeSavedCities().flatMapLatest { cities ->
        if (cities.isEmpty()) {
            flowOf(emptyMap())
        } else {
            val flows = cities.map { city -> aiAdviceRepository.observeCachedAdvice(city.cityId) }
            combine(flows) { results ->
                cities.mapIndexedNotNull { index, city ->
                    results[index]?.let { city.cityId to it }
                }.toMap()
            }
        }
    }

    /** 对外暴露的只读天气 UI 状态流。 */
    val uiState: StateFlow<WeatherUiState> = combine(
        cityRepository.observeSavedCities(),
        bundlesFlow,
        adviceFlow,
        refreshState
    ) { cities, bundles, advices, meta ->
        WeatherUiState(
            cities = cities,
            bundles = bundles,
            adviceMap = advices,
            isRefreshing = meta.isRefreshing,
            isOffline = meta.isOffline,
            statusMessage = meta.statusMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WeatherUiState()
    )

    /**
     * 刷新指定城市的远端天气数据；若断网失败则自动进入离线提示态并保留本地缓存。
     */
    fun refreshCity(cityId: String, forceRefresh: Boolean = true) {
        viewModelScope.launch {
            refreshState.update { it.copy(isRefreshing = true, statusMessage = null) }
            val result = weatherRepository.refreshWeather(cityId, forceRefresh)
            refreshState.update {
                if (result.isSuccess) {
                    it.copy(isRefreshing = false, isOffline = false, statusMessage = null)
                } else {
                    it.copy(
                        isRefreshing = false,
                        isOffline = true,
                        statusMessage = "当前网络不可用，已展示本地缓存数据"
                    )
                }
            }
        }
    }
}
