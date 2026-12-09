package com.skywhisper.weather.ui.ai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.skywhisper.weather.data.repository.AiAdviceRepository
import com.skywhisper.weather.model.AiAdvice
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
 * AI 智能生活建议页面 UI 状态。
 */
data class AiAdviceUiState(
    val selectedPreference: String = "默认通用",
    val advice: AiAdvice? = null,
    val isGenerating: Boolean = false,
    val errorMessage: String? = null
)

/**
 * 大语言模型智能生活建议 ViewModel（负责人：成员 A）。
 * 订阅指定城市的本地缓存建议，并支持按个性化场景标签触发重新生成。
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AiAdviceViewModel(
    private val aiAdviceRepository: AiAdviceRepository
) : ViewModel() {

    private val activeCityIdFlow = MutableStateFlow<String?>(null)
    private val metaFlow = MutableStateFlow(MetaState())

    private data class MetaState(
        val selectedPreference: String = "默认通用",
        val isGenerating: Boolean = false,
        val errorMessage: String? = null
    )

    private val cachedAdviceFlow = activeCityIdFlow.flatMapLatest { cityId ->
        if (cityId == null) flowOf(null) else aiAdviceRepository.observeCachedAdvice(cityId)
    }

    val uiState: StateFlow<AiAdviceUiState> = combine(
        cachedAdviceFlow,
        metaFlow
    ) { advice, meta ->
        AiAdviceUiState(
            selectedPreference = meta.selectedPreference,
            advice = advice,
            isGenerating = meta.isGenerating,
            errorMessage = meta.errorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AiAdviceUiState()
    )

    fun bindCity(cityId: String) {
        if (activeCityIdFlow.value != cityId) {
            activeCityIdFlow.value = cityId
        }
    }

    fun selectPreference(tag: String, bundle: WeatherBundle?) {
        metaFlow.update { it.copy(selectedPreference = tag) }
        if (bundle != null) {
            generate(bundle, tag)
        }
    }

    fun generate(bundle: WeatherBundle, preferenceTag: String = metaFlow.value.selectedPreference) {
        viewModelScope.launch {
            metaFlow.update { it.copy(isGenerating = true, errorMessage = null) }
            val result = aiAdviceRepository.generateAdvice(bundle, preferenceTag)
            metaFlow.update {
                if (result.isSuccess) {
                    it.copy(isGenerating = false, errorMessage = null)
                } else {
                    it.copy(
                        isGenerating = false,
                        errorMessage = result.exceptionOrNull()?.message ?: "生成失败，请稍后重试"
                    )
                }
            }
        }
    }
}
