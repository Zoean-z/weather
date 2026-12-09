package com.skywhisper.weather

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.skywhisper.weather.di.AppContainer

/**
 * 应用程序全局入口类（负责人：成员 A）。
 * 负责初始化全局依赖容器 [AppContainer] 及极端天气预警通知渠道。
 */
class SkyWhisperApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(applicationContext)
        createWeatherAlertChannel()
    }

    /**
     * 创建极端天气预警通知渠道（兼容 Android 8.0+ 及目标测试环境 Android 11.0 API 30）。
     */
    private fun createWeatherAlertChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_WEATHER_ALERT,
                "极端天气预警",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "当关注城市发布暴雨、大风、寒潮等气象预警时及时提醒"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_WEATHER_ALERT = "skywhisper_weather_alert"
    }
}
