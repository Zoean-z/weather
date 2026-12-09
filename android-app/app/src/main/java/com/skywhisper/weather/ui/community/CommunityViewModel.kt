package com.skywhisper.weather.ui.community

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.skywhisper.weather.data.repository.AuthRepository
import com.skywhisper.weather.data.repository.PhotoRepository
import com.skywhisper.weather.model.LivePhoto
import com.skywhisper.weather.model.UserInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 城市实景共享广场与上传页 UI 状态。
 */
data class CommunityUiState(
    val photos: List<LivePhoto> = emptyList(),
    val currentUser: UserInfo? = null,
    val isLoading: Boolean = false,
    val isUploading: Boolean = false,
    val message: String? = null
)

/**
 * 实景社区与认证 ViewModel（负责人：成员 A）。
 * 严格依赖冻结的 [PhotoRepository] 与 [AuthRepository] 接口。
 */
class CommunityViewModel(
    private val photoRepository: PhotoRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val internalState = MutableStateFlow(InternalState())

    private data class InternalState(
        val photos: List<LivePhoto> = emptyList(),
        val isLoading: Boolean = false,
        val isUploading: Boolean = false,
        val message: String? = null
    )

    val uiState: StateFlow<CommunityUiState> = combine(
        internalState,
        authRepository.observeCurrentUser()
    ) { state, user ->
        CommunityUiState(
            photos = state.photos,
            currentUser = user,
            isLoading = state.isLoading,
            isUploading = state.isUploading,
            message = state.message
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CommunityUiState()
    )

    fun loadPhotos(cityId: String) {
        viewModelScope.launch {
            internalState.update { it.copy(isLoading = true, message = null) }
            val result = photoRepository.getCityPhotos(cityId = cityId, page = 1, pageSize = 20)
            internalState.update {
                result.fold(
                    onSuccess = { list -> it.copy(photos = list, isLoading = false) },
                    onFailure = { err ->
                        it.copy(isLoading = false, message = err.message ?: "实景加载失败，请稍后重试")
                    }
                )
            }
        }
    }

    fun toggleLike(photoId: Long) {
        viewModelScope.launch {
            val result = photoRepository.toggleLike(photoId)
            result.onSuccess { (isLiked, likeCount) ->
                internalState.update { state ->
                    state.copy(
                        photos = state.photos.map { item ->
                            if (item.id == photoId) item.copy(isLiked = isLiked, likeCount = likeCount) else item
                        }
                    )
                }
            }.onFailure { err ->
                internalState.update { it.copy(message = err.message ?: "请先登录后再点赞") }
            }
        }
    }

    fun deletePhoto(photoId: Long) {
        viewModelScope.launch {
            photoRepository.deletePhoto(photoId).onSuccess {
                internalState.update { state ->
                    state.copy(
                        photos = state.photos.filterNot { it.id == photoId },
                        message = "已删除该实景"
                    )
                }
            }.onFailure { err ->
                internalState.update { it.copy(message = err.message ?: "删除失败") }
            }
        }
    }

    fun uploadPhoto(
        imageUri: Uri,
        cityId: String,
        cityName: String,
        description: String,
        weatherTag: String,
        tempSnapshot: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            internalState.update { it.copy(isUploading = true, message = null) }
            val res = photoRepository.uploadPhoto(
                imageUri = imageUri,
                cityId = cityId,
                cityName = cityName,
                description = description,
                weatherTag = weatherTag,
                tempSnapshot = tempSnapshot
            )
            res.onSuccess { newPhoto ->
                internalState.update { state ->
                    state.copy(
                        isUploading = false,
                        photos = listOf(newPhoto) + state.photos,
                        message = "实景发布成功！"
                    )
                }
                onSuccess()
            }.onFailure { err ->
                internalState.update {
                    it.copy(isUploading = false, message = err.message ?: "上传失败，请检查网络")
                }
            }
        }
    }

    fun login(username: String, password: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            internalState.update { it.copy(isLoading = true, message = null) }
            authRepository.login(username, password)
                .onSuccess {
                    internalState.update { it.copy(isLoading = false, message = "欢迎回来") }
                    onSuccess()
                }
                .onFailure { err ->
                    internalState.update { it.copy(isLoading = false, message = err.message ?: "登录失败") }
                }
        }
    }

    fun register(username: String, password: String, nickname: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            internalState.update { it.copy(isLoading = true, message = null) }
            authRepository.register(username, password, nickname)
                .onSuccess {
                    internalState.update { it.copy(isLoading = false, message = "注册并登录成功") }
                    onSuccess()
                }
                .onFailure { err ->
                    internalState.update { it.copy(isLoading = false, message = err.message ?: "注册失败") }
                }
        }
    }

    fun logout() {
        viewModelScope.launch { authRepository.logout() }
    }

    fun clearMessage() {
        internalState.update { it.copy(message = null) }
    }
}
