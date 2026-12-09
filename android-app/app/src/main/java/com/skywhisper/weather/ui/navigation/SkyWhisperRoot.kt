package com.skywhisper.weather.ui.navigation

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.skywhisper.weather.di.AppContainer
import com.skywhisper.weather.ui.ai.AiAdviceScreen
import com.skywhisper.weather.ui.ai.AiAdviceViewModel
import com.skywhisper.weather.ui.city.CityManageScreen
import com.skywhisper.weather.ui.city.CitySearchScreen
import com.skywhisper.weather.ui.city.CityViewModel
import com.skywhisper.weather.ui.community.AuthScreen
import com.skywhisper.weather.ui.community.CommunityScreen
import com.skywhisper.weather.ui.community.CommunityViewModel
import com.skywhisper.weather.ui.community.PhotoUploadScreen
import com.skywhisper.weather.ui.components.FloatingBottomDock
import com.skywhisper.weather.ui.weather.WeatherScreen
import com.skywhisper.weather.ui.weather.WeatherViewModel

/**
 * 晴语天气根导航容器（负责人：成员 A）。
 *
 * 动效编排：
 * - 首页 ↔ 城市管理页：退出首页时执行 0.86x 收缩淡出，返回首页时执行 0.86x → 1.0x 展开还原动效
 * - 一级 Tab（天气 / 实景 / AI建议）切换：执行 0.95x 轻盈呼吸缩放 + 淡入淡出转场
 * - 底部悬浮玻璃胶囊导航栏仅在一级 Tab 展示，进入二级页面自动向下滑出隐藏
 */
@Composable
fun SkyWhisperRoot(container: AppContainer) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.WEATHER

    val weatherViewModel: WeatherViewModel = viewModel(
        factory = simpleFactory {
            WeatherViewModel(
                cityRepository = container.cityRepository,
                weatherRepository = container.weatherRepository,
                aiAdviceRepository = container.aiAdviceRepository
            )
        }
    )
    val cityViewModel: CityViewModel = viewModel(
        factory = simpleFactory {
            CityViewModel(
                cityRepository = container.cityRepository,
                weatherRepository = container.weatherRepository
            )
        }
    )
    val communityViewModel: CommunityViewModel = viewModel(
        factory = simpleFactory {
            CommunityViewModel(
                photoRepository = container.photoRepository,
                authRepository = container.authRepository
            )
        }
    )
    val aiAdviceViewModel: AiAdviceViewModel = viewModel(
        factory = simpleFactory {
            AiAdviceViewModel(aiAdviceRepository = container.aiAdviceRepository)
        }
    )

    val weatherState by weatherViewModel.uiState.collectAsStateWithLifecycle()
    var selectedCityIndex by rememberSaveable { mutableIntStateOf(0) }

    val safeIndex = if (weatherState.cities.isEmpty()) 0 else selectedCityIndex.coerceIn(0, weatherState.cities.lastIndex)
    val activeCity = weatherState.cities.getOrNull(safeIndex)
    val activeBundle = activeCity?.let { weatherState.bundles[it.cityId] }

    val topLevelRoutes = setOf(Routes.WEATHER, Routes.COMMUNITY, Routes.AI_ADVICE)
    val showBottomDock = currentRoute in topLevelRoutes

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = Routes.WEATHER,
            modifier = Modifier.fillMaxSize()
        ) {
            // 1. 主天气页（带收缩退场与展开还原动效）
            composable(
                route = Routes.WEATHER,
                enterTransition = {
                    if (initialState.destination.route == Routes.CITY_MANAGE) {
                        scaleIn(
                            initialScale = 0.86f,
                            animationSpec = tween(340, easing = FastOutSlowInEasing)
                        ) + fadeIn(tween(260))
                    } else {
                        scaleIn(initialScale = 0.96f, animationSpec = tween(240)) + fadeIn(tween(220))
                    }
                },
                exitTransition = {
                    if (targetState.destination.route == Routes.CITY_MANAGE) {
                        scaleOut(
                            targetScale = 0.86f,
                            animationSpec = tween(300, easing = FastOutSlowInEasing)
                        ) + fadeOut(tween(220))
                    } else {
                        scaleOut(targetScale = 0.96f, animationSpec = tween(200)) + fadeOut(tween(180))
                    }
                },
                popEnterTransition = {
                    scaleIn(
                        initialScale = 0.86f,
                        animationSpec = tween(340, easing = FastOutSlowInEasing)
                    ) + fadeIn(tween(260))
                }
            ) {
                WeatherScreen(
                    viewModel = weatherViewModel,
                    selectedCityIndex = safeIndex,
                    onCityIndexChanged = { selectedCityIndex = it },
                    onOpenCityManage = { navController.navigate(Routes.CITY_MANAGE) },
                    onOpenAiAdvice = {
                        navController.navigate(Routes.AI_ADVICE) {
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }

            // 2. 城市实景广场页
            composable(
                route = Routes.COMMUNITY,
                enterTransition = { scaleIn(initialScale = 0.96f, animationSpec = tween(240)) + fadeIn(tween(220)) },
                exitTransition = { scaleOut(targetScale = 0.96f, animationSpec = tween(200)) + fadeOut(tween(180)) }
            ) {
                CommunityScreen(
                    viewModel = communityViewModel,
                    cities = weatherState.cities,
                    currentCity = activeCity,
                    onSelectCityIndex = { selectedCityIndex = it },
                    onOpenUpload = { city ->
                        val encodedName = Uri.encode(city.name)
                        navController.navigate(Routes.photoUpload(city.cityId, encodedName))
                    },
                    onOpenAuth = { navController.navigate(Routes.AUTH) }
                )
            }

            // 3. AI 智能生活建议页
            composable(
                route = Routes.AI_ADVICE,
                enterTransition = { scaleIn(initialScale = 0.96f, animationSpec = tween(240)) + fadeIn(tween(220)) },
                exitTransition = { scaleOut(targetScale = 0.96f, animationSpec = tween(200)) + fadeOut(tween(180)) }
            ) {
                AiAdviceScreen(
                    viewModel = aiAdviceViewModel,
                    bundle = activeBundle
                )
            }

            // 4. 城市管理页（从卡片列表轻盈浮入，点选后收缩展开回主天气页）
            composable(
                route = Routes.CITY_MANAGE,
                enterTransition = {
                    fadeIn(tween(260)) + slideInVertically(tween(280, easing = FastOutSlowInEasing)) { it / 16 }
                },
                exitTransition = {
                    fadeOut(tween(200)) + scaleOut(targetScale = 0.95f, animationSpec = tween(220))
                },
                popExitTransition = {
                    fadeOut(tween(200)) + scaleOut(targetScale = 0.94f, animationSpec = tween(240))
                }
            ) {
                CityManageScreen(
                    viewModel = cityViewModel,
                    onBack = { navController.popBackStack() },
                    onOpenSearch = { navController.navigate(Routes.CITY_SEARCH) },
                    onSelectCity = { index ->
                        selectedCityIndex = index
                        navController.popBackStack()
                    }
                )
            }

            // 5. 城市搜索添加页
            composable(
                route = Routes.CITY_SEARCH,
                enterTransition = { scaleIn(initialScale = 0.94f, animationSpec = tween(240)) + fadeIn(tween(200)) },
                popExitTransition = { scaleOut(targetScale = 0.94f, animationSpec = tween(200)) + fadeOut(tween(180)) }
            ) {
                CitySearchScreen(
                    viewModel = cityViewModel,
                    onBack = { navController.popBackStack() },
                    onCityAdded = { navController.popBackStack() }
                )
            }

            // 6. 实景图片发布页
            composable(
                route = Routes.PHOTO_UPLOAD,
                arguments = listOf(
                    navArgument("cityId") { type = NavType.StringType },
                    navArgument("cityName") { type = NavType.StringType }
                ),
                enterTransition = {
                    slideInVertically(tween(280, easing = FastOutSlowInEasing)) { it / 8 } + fadeIn(tween(220))
                },
                popExitTransition = {
                    slideOutVertically(tween(220)) { it / 8 } + fadeOut(tween(180))
                }
            ) { entry ->
                val cityId = entry.arguments?.getString("cityId").orEmpty()
                val cityName = Uri.decode(entry.arguments?.getString("cityName").orEmpty())
                val now = weatherState.bundles[cityId]?.now
                PhotoUploadScreen(
                    cityId = cityId,
                    cityName = cityName,
                    weatherTag = now?.text ?: "晴",
                    tempSnapshot = now?.let { "${it.temp}℃" } ?: "--℃",
                    viewModel = communityViewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            // 7. 轻量级登录/注册页
            composable(
                route = Routes.AUTH,
                enterTransition = { scaleIn(initialScale = 0.94f, animationSpec = tween(240)) + fadeIn(tween(200)) },
                popExitTransition = { scaleOut(targetScale = 0.94f, animationSpec = tween(200)) + fadeOut(tween(180)) }
            ) {
                AuthScreen(
                    viewModel = communityViewModel,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        // 悬浮毛玻璃胶囊底部导航栏（二级页面自动滑出隐藏）
        AnimatedVisibility(
            visible = showBottomDock,
            enter = slideInVertically(tween(260)) { it } + fadeIn(tween(200)),
            exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(160)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            FloatingBottomDock(
                currentRoute = currentRoute,
                isLightSurface = currentRoute == Routes.COMMUNITY,
                pageCount = weatherState.cities.size,
                currentPage = safeIndex,
                onSelectRoute = { target ->
                    if (target != currentRoute) {
                        navController.navigate(target) {
                            popUpTo(Routes.WEATHER) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                }
            )
        }
    }
}

/** 轻量 ViewModelFactory 辅助函数，减少样板代码。 */
private inline fun <reified VM : ViewModel> simpleFactory(
    crossinline creator: () -> VM
): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = creator() as T
}
