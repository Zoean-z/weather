package com.skywhisper.weather.ui.settings

import android.content.Context
import com.skywhisper.weather.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.roundToInt

/**
 * 晴语天气轻量应用偏好数据模型（纯前端本地存储，不影响 B/C 契约）。
 */
data class AppSettings(
    val useFahrenheit: Boolean = false,
    val enableParticles: Boolean = true,
    val enableAlertNotifications: Boolean = true,
    val backendBaseUrl: String = BuildConfig.BACKEND_BASE_URL
)

/**
 * 温度单位换算辅助函数：根据当前设置将摄氏度转换为展示数值。
 */
fun displayTemp(celsius: Int, useFahrenheit: Boolean): Int =
    if (useFahrenheit) (celsius * 9.0 / 5.0 + 32.0).roundToInt() else celsius

/** 返回当前温度单位后缀。 */
fun tempUnitSymbol(useFahrenheit: Boolean): String = if (useFahrenheit) "°F" else "°C"

/**
 * 基于 SharedPreferences 的轻量级本地设置管理器（负责人：成员 A）。
 * 负责持久化温度单位、动态粒子开关、预警通知开关以及答辩联调用后端服务器地址。
 */
class AppSettingsStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadInitial())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun loadInitial(): AppSettings = AppSettings(
        useFahrenheit = prefs.getBoolean(KEY_USE_FAHRENHEIT, false),
        enableParticles = prefs.getBoolean(KEY_ENABLE_PARTICLES, true),
        enableAlertNotifications = prefs.getBoolean(KEY_ENABLE_ALERTS, true),
        backendBaseUrl = prefs.getString(KEY_BACKEND_URL, BuildConfig.BACKEND_BASE_URL)
            ?.ifBlank { BuildConfig.BACKEND_BASE_URL }
            ?: BuildConfig.BACKEND_BASE_URL
    )

    fun setUseFahrenheit(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_USE_FAHRENHEIT, enabled).apply()
        _settings.update { it.copy(useFahrenheit = enabled) }
    }

    fun setEnableParticles(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLE_PARTICLES, enabled).apply()
        _settings.update { it.copy(enableParticles = enabled) }
    }

    fun setEnableAlertNotifications(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLE_ALERTS, enabled).apply()
        _settings.update { it.copy(enableAlertNotifications = enabled) }
    }

    fun updateBackendBaseUrl(url: String) {
        val raw = url.trim().trimEnd('/')
        val cleaned = when {
            raw.isBlank() -> BuildConfig.BACKEND_BASE_URL
            raw.startsWith("http://", ignoreCase = true) ||
                raw.startsWith("https://", ignoreCase = true) -> raw
            else -> "http://$raw"
        }
        prefs.edit().putString(KEY_BACKEND_URL, cleaned).apply()
        _settings.update { it.copy(backendBaseUrl = cleaned) }
    }

    fun resetBackendBaseUrl() {
        updateBackendBaseUrl(BuildConfig.BACKEND_BASE_URL)
    }

    companion object {
        private const val PREFS_NAME = "skywhisper_ui_prefs"
        private const val KEY_USE_FAHRENHEIT = "use_fahrenheit"
        private const val KEY_ENABLE_PARTICLES = "enable_particles"
        private const val KEY_ENABLE_ALERTS = "enable_alerts"
        private const val KEY_BACKEND_URL = "backend_base_url"
    }
}
