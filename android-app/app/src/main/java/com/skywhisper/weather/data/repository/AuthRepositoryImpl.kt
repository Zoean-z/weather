package com.skywhisper.weather.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.skywhisper.weather.data.remote.BackendApiService
import com.skywhisper.weather.data.remote.dto.backend.AuthDataDto
import com.skywhisper.weather.data.remote.dto.backend.LoginRequestDto
import com.skywhisper.weather.data.remote.dto.backend.RegisterRequestDto
import com.skywhisper.weather.data.remote.dto.backend.requireData
import com.skywhisper.weather.data.remote.dto.backend.runBackendCall
import com.skywhisper.weather.model.UserInfo
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * 登录态 DataStore 文件名。
 *
 * 使用 top-level 属性委托保证整个进程内只创建一个 DataStore 实例，
 * AuthRepositoryImpl / PhotoRepositoryImpl 共享同一份 Token。
 */
private val Context.authDataStore by preferencesDataStore(name = "skywhisper_auth")

/**
 * 登录态本地存储（负责人：成员 C）。
 *
 * 负责把 JWT 与用户信息持久化到 DataStore Preferences，
 * 并通过 [currentUser] 向 UI 暴露可观察的登录状态。
 */
class TokenDataStore(private val context: Context) {

    private object Keys {
        val userId = longPreferencesKey("user_id")
        val username = stringPreferencesKey("username")
        val nickname = stringPreferencesKey("nickname")
        val accessToken = stringPreferencesKey("access_token")
    }

    /** 当前登录用户；未登录或数据损坏时发射 null。 */
    val currentUser: Flow<UserInfo?> = context.authDataStore.data
        .catch { exception ->
            // DataStore 读取异常（如文件损坏）时按未登录处理，避免直接崩溃
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            val token = preferences[Keys.accessToken]?.takeIf { it.isNotBlank() } ?: return@map null
            val userId = preferences[Keys.userId] ?: return@map null
            UserInfo(
                userId = userId,
                username = preferences[Keys.username].orEmpty(),
                nickname = preferences[Keys.nickname].orEmpty(),
                accessToken = token
            )
        }

    /** 持久化登录成功后的用户信息与 JWT。 */
    suspend fun save(user: UserInfo) {
        context.authDataStore.edit { preferences ->
            preferences[Keys.userId] = user.userId
            preferences[Keys.username] = user.username
            preferences[Keys.nickname] = user.nickname
            preferences[Keys.accessToken] = user.accessToken
        }
    }

    /** 退出登录，清空本地 Token。 */
    suspend fun clear() {
        context.authDataStore.edit { preferences -> preferences.clear() }
    }

    /** 读取当前 Token；PhotoRepositoryImpl 用它给需要鉴权的接口加 Bearer 头。 */
    suspend fun currentToken(): String? = currentUser.first()?.accessToken
}

/**
 * 用户认证仓库实现（负责人：成员 C）。
 *
 * 登录/注册成功后自动持久化 JWT；UI 通过 [observeCurrentUser] 订阅登录态，
 * 冷启动时会自动恢复上次登录状态。
 */
class AuthRepositoryImpl(
    private val api: BackendApiService,
    private val tokenDataStore: TokenDataStore
) : AuthRepository {

    override fun observeCurrentUser(): Flow<UserInfo?> = tokenDataStore.currentUser

    override suspend fun login(username: String, password: String): Result<UserInfo> = runBackendCall {
        val cleanUsername = validateUsername(username)
        validatePassword(password)

        val data = api.login(LoginRequestDto(cleanUsername, password)).requireData()
        val user = data.toUserInfo()
        tokenDataStore.save(user)
        user
    }

    override suspend fun register(
        username: String,
        password: String,
        nickname: String
    ): Result<UserInfo> = runBackendCall {
        val cleanUsername = validateUsername(username)
        validatePassword(password)
        val cleanNickname = nickname.trim()
        require(cleanNickname.isNotEmpty()) { "昵称不能为空" }
        require(cleanNickname.length <= 20) { "昵称不能超过 20 个字符" }

        val data = api.register(
            RegisterRequestDto(
                username = cleanUsername,
                password = password,
                nickname = cleanNickname
            )
        ).requireData()
        val user = data.toUserInfo()
        tokenDataStore.save(user)
        user
    }

    override suspend fun logout() {
        tokenDataStore.clear()
    }

    private fun validateUsername(username: String): String {
        val trimmed = username.trim()
        require(trimmed.length in 3..20) { "用户名长度需为 3~20 位" }
        require(trimmed.all { it.isLetterOrDigit() || it == '_' }) {
            "用户名只能包含字母、数字和下划线"
        }
        return trimmed
    }

    private fun validatePassword(password: String) {
        require(password.length in 6..64) { "密码长度需为 6~64 位" }
    }

    private fun AuthDataDto.toUserInfo(): UserInfo = UserInfo(
        userId = userId,
        username = username,
        nickname = nickname,
        accessToken = accessToken
    )
}
