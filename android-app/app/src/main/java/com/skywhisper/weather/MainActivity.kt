package com.skywhisper.weather

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.skywhisper.weather.ui.navigation.SkyWhisperRoot
import com.skywhisper.weather.ui.theme.SkyWhisperTheme

/**
 * 单 Activity 主入口（负责人：成员 A）。
 * 承载 Jetpack Compose 根界面与导航容器。
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as SkyWhisperApp).container
        setContent {
            SkyWhisperTheme {
                SkyWhisperRoot(container = appContainer)
            }
        }
    }
}
