package com.skywhisper.weather.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.skywhisper.weather.di.AppContainer

/**
 * 应用根导航外壳（负责人：成员 A）。
 * 后续在 feat/ui-frontend 分支中逐步替换为完整的天气首页、实景广场与 AI 建议页面。
 */
@Composable
fun SkyWhisperRoot(container: AppContainer) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.WEATHER

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = currentRoute == Routes.WEATHER,
                    onClick = { navController.navigate(Routes.WEATHER) { launchSingleTop = true } },
                    icon = { Icon(Icons.Rounded.WbSunny, contentDescription = "天气") },
                    label = { Text("天气") }
                )
                NavigationBarItem(
                    selected = currentRoute == Routes.COMMUNITY,
                    onClick = { navController.navigate(Routes.COMMUNITY) { launchSingleTop = true } },
                    icon = { Icon(Icons.Rounded.PhotoCamera, contentDescription = "实景") },
                    label = { Text("实景") }
                )
                NavigationBarItem(
                    selected = currentRoute == Routes.AI_ADVICE,
                    onClick = { navController.navigate(Routes.AI_ADVICE) { launchSingleTop = true } },
                    icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = "AI建议") },
                    label = { Text("AI建议") }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.WEATHER,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Routes.WEATHER) {
                PlaceholderScreen("晴语天气 · 首页脚手架就绪")
            }
            composable(Routes.COMMUNITY) {
                PlaceholderScreen("城市实景广场 · 脚手架就绪")
            }
            composable(Routes.AI_ADVICE) {
                PlaceholderScreen("AI 智能生活建议 · 脚手架就绪")
            }
        }
    }
}

@Composable
private fun PlaceholderScreen(title: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text = title)
    }
}
