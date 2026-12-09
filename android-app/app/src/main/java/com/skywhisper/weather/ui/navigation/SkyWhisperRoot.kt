package com.skywhisper.weather.ui.navigation

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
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
import com.skywhisper.weather.model.WeatherCondition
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

private fun tabOrder(route: String?): Int = when (route) {
    Routes.WEATHER -> 0
    Routes.COMMUNITY -> 1
    Routes.AI_ADVICE -> 2
    else -> -1
}

private fun tabEnterTransition(fromRoute: String?, toRoute: String?): EnterTransition {
    val from = tabOrder(fromRoute)
    val to = tabOrder(toRoute)
    if (from == -1 || to == -1 || from == to) {
        return fadeIn(tween(260))
    }
    val dir = if (to > from) 1 else -1
    return slideInHorizontally(
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        initialOffsetX = { fullWidth -> (fullWidth * 0.28f * dir).toInt() }
    ) + fadeIn(tween(260))
}

private fun tabExitTransition(fromRoute: String?, toRoute: String?): ExitTransition {
    val from = tabOrder(fromRoute)
    val to = tabOrder(toRoute)
    if (from == -1 || to == -1 || from == to) {
        return fadeOut(tween(220))
    }
    val dir = if (to > from) -1 else 1
    return slideOutHorizontally(
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        targetOffsetX = { fullWidth -> (fullWidth * 0.16f * dir).toInt() }
    ) + fadeOut(tween(220))
}

/**
 * 晴语天气根导航容器（负责人：成员 A）。
 *
 * 动效编排：
 * 1. 首页 ↔ 城市管理页：使用 [SharedTransitionLayout] 共享元素转场，实现“点击城市胶囊展开放大满屏 / 返回城市管理收缩成胶囊落位”
 * 2. 一级 Tab（天气 / 实景 / AI建议）：方向感知的左右温和渐变滑入滑出 + 底部毛玻璃胶囊平滑滑移
 * 3. 全应用共享当前城市天气状态，确保实景、发布、登录、AI 页保持统一的大气视觉基调
 */
@OptIn(ExperimentalSharedTransitionApi::class)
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
    val activeCondition = activeBundle?.now?.condition ?: WeatherCondition.OVERCAST

    val topLevelRoutes = setOf(Routes.WEATHER, Routes.COMMUNITY, Routes.AI_ADVICE)
    val showBottomDock = currentRoute in topLevelRoutes

    SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = Routes.WEATHER,
                modifier = Modifier.fillMaxSize()
            ) {
                // 1. 主天气页（与城市管理页共享胶囊展开/收缩元素；与其他 Tab 左右渐变滑入）
                composable(
                    route = Routes.WEATHER,
                    enterTransition = {
                        if (initialState.destination.route == Routes.CITY_MANAGE) {
                            fadeIn(tween(260))
                        } else {
                            tabEnterTransition(initialState.destination.route, Routes.WEATHER)
                        }
                    },
                    exitTransition = {
                        if (targetState.destination.route == Routes.CITY_MANAGE) {
                            fadeOut(tween(220))
                        } else {
                            tabExitTransition(Routes.WEATHER, targetState.destination.route)
                        }
                    },
                    popEnterTransition = {
                        if (initialState.destination.route == Routes.CITY_MANAGE) {
                            fadeIn(tween(260))
                        } else {
                            tabEnterTransition(initialState.destination.route, Routes.WEATHER)
                        }
                    }
                ) {
                    WeatherScreen(
                        viewModel = weatherViewModel,
                        selectedCityIndex = safeIndex,
                        onCityIndexChanged = { selectedCityIndex = it },
                        onOpenCityManage = { navController.navigate(Routes.CITY_MANAGE) },
                        onOpenAiAdvice = {
                            navController.navigate(Routes.AI_ADVICE) {
                                popUpTo(Routes.WEATHER) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        sharedTransitionScope = this@SharedTransitionLayout,
                        animatedVisibilityScope = this
                    )
                }

                // 2. 城市实景广场页（左右方向感知渐变滑入）
                composable(
                    route = Routes.COMMUNITY,
                    enterTransition = { tabEnterTransition(initialState.destination.route, Routes.COMMUNITY) },
                    exitTransition = { tabExitTransition(Routes.COMMUNITY, targetState.destination.route) },
                    popEnterTransition = { tabEnterTransition(initialState.destination.route, Routes.COMMUNITY) },
                    popExitTransition = { tabExitTransition(Routes.COMMUNITY, targetState.destination.route) }
                ) {
                    CommunityScreen(
                        viewModel = communityViewModel,
                        cities = weatherState.cities,
                        currentCity = activeCity,
                        weatherCondition = activeCondition,
                        onSelectCityIndex = { selectedCityIndex = it },
                        onOpenUpload = { city ->
                            val encodedName = Uri.encode(city.name)
                            navController.navigate(Routes.photoUpload(city.cityId, encodedName))
                        },
                        onOpenAuth = { navController.navigate(Routes.AUTH) }
                    )
                }

                // 3. AI 智能生活建议页（左右方向感知渐变滑入）
                composable(
                    route = Routes.AI_ADVICE,
                    enterTransition = { tabEnterTransition(initialState.destination.route, Routes.AI_ADVICE) },
                    exitTransition = { tabExitTransition(Routes.AI_ADVICE, targetState.destination.route) },
                    popEnterTransition = { tabEnterTransition(initialState.destination.route, Routes.AI_ADVICE) },
                    popExitTransition = { tabExitTransition(Routes.AI_ADVICE, targetState.destination.route) }
                ) {
                    AiAdviceScreen(
                        viewModel = aiAdviceViewModel,
                        bundle = activeBundle,
                        weatherCondition = activeCondition
                    )
                }

                // 4. 城市管理页（与主天气页共享元素胶囊收缩/展开）
                composable(
                    route = Routes.CITY_MANAGE,
                    enterTransition = { fadeIn(tween(260)) },
                    exitTransition = { fadeOut(tween(220)) },
                    popEnterTransition = { fadeIn(tween(240)) },
                    popExitTransition = { fadeOut(tween(220)) }
                ) {
                    CityManageScreen(
                        viewModel = cityViewModel,
                        onBack = { navController.popBackStack() },
                        onOpenSearch = { navController.navigate(Routes.CITY_SEARCH) },
                        onSelectCity = { index ->
                            selectedCityIndex = index
                            navController.popBackStack()
                        },
                        sharedTransitionScope = this@SharedTransitionLayout,
                        animatedVisibilityScope = this
                    )
                }

                // 5. 城市搜索添加页
                composable(
                    route = Routes.CITY_SEARCH,
                    enterTransition = { scaleIn(initialScale = 0.95f, animationSpec = tween(240)) + fadeIn(tween(200)) },
                    popExitTransition = { scaleOut(targetScale = 0.95f, animationSpec = tween(200)) + fadeOut(tween(180)) }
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
                        weatherCondition = now?.condition ?: activeCondition,
                        viewModel = communityViewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                // 7. 轻量级登录/注册页
                composable(
                    route = Routes.AUTH,
                    enterTransition = {
                        slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { it / 4 } + fadeIn(tween(220))
                    },
                    popExitTransition = {
                        slideOutHorizontally(tween(220)) { it / 4 } + fadeOut(tween(180))
                    }
                ) {
                    AuthScreen(
                        weatherCondition = activeCondition,
                        viewModel = communityViewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            // 悬浮毛玻璃胶囊底部导航栏
            AnimatedVisibility(
                visible = showBottomDock,
                enter = slideInVertically(tween(260)) { it } + fadeIn(tween(200)),
                exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(160)),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                FloatingBottomDock(
                    currentRoute = currentRoute,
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
}

private inline fun <reified VM : ViewModel> simpleFactory(
    crossinline creator: () -> VM
): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = creator() as T
}
