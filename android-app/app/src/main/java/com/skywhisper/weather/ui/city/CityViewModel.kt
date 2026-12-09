package com.skywhisper.weather.ui.city

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.skywhisper.weather.data.repository.CityRepository
import com.skywhisper.weather.data.repository.WeatherRepository
import com.skywhisper.weather.model.City
import com.skywhisper.weather.model.WeatherBundle
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * 城市管理与搜索页聚合 UI 状态。
 */
data class CityManageUiState(
    val savedCities: List<City> = emptyList(),
    val previews: Map<String, WeatherBundle> = emptyMap(),
    val searchQuery: String = "",
    val searchResults: List<City> = emptyList(),
    val isSearching: Boolean = false
)

/**
 * 城市管理与搜索 ViewModel（负责人：成员 A）。
 * 通过冻结的 [CityRepository] 与 [WeatherRepository] 接口管理多城市与实时防抖搜索。
 */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class CityViewModel(
    private val cityRepository: CityRepository,
    private val weatherRepository: WeatherRepository
) : ViewModel() {

    private val queryFlow = MutableStateFlow("")
    private val searchResultFlow = MutableStateFlow<List<City>>(emptyList())
    private val isSearchingFlow = MutableStateFlow(false)

    private val previewsFlow = cityRepository.observeSavedCities().flatMapLatest { cities ->
        if (cities.isEmpty()) {
            flowOf(emptyMap())
        } else {
            combine(cities.map { weatherRepository.observeWeather(it.cityId) }) { list ->
                cities.mapIndexedNotNull { idx, c -> list[idx]?.let { c.cityId to it } }.toMap()
            }
        }
    }

    val uiState: StateFlow<CityManageUiState> = combine(
        cityRepository.observeSavedCities(),
        previewsFlow,
        queryFlow,
        searchResultFlow,
        isSearchingFlow
    ) { saved, previews, query, results, searching ->
        CityManageUiState(
            savedCities = saved,
            previews = previews,
            searchQuery = query,
            searchResults = results,
            isSearching = searching
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CityManageUiState()
    )

    init {
        // 300ms 防抖搜索，避免用户输入每个字都发起网络请求
        viewModelScope.launch {
            queryFlow
                .debounce(300)
                .distinctUntilChanged()
                .collect { q ->
                    isSearchingFlow.value = true
                    val res = cityRepository.searchCities(q)
                    searchResultFlow.value = res.getOrDefault(emptyList())
                    isSearchingFlow.value = false
                }
        }
    }

    fun updateSearchQuery(query: String) {
        queryFlow.value = query
    }

    fun addCity(city: City) {
        viewModelScope.launch {
            cityRepository.addCity(city)
            weatherRepository.refreshWeather(city.cityId, forceRefresh = false)
        }
    }

    fun deleteCity(cityId: String) {
        viewModelScope.launch {
            cityRepository.deleteCity(cityId)
        }
    }

    fun setDefaultCity(cityId: String) {
        viewModelScope.launch {
            cityRepository.setDefaultCity(cityId)
        }
    }
}
