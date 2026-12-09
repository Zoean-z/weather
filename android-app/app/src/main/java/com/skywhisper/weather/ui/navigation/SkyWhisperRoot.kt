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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
import com.skywhisper.weather.ui.components.WeatherBackdrop
import com.skywhisper.weather.ui.settings.AppSettingsStore
import com.skywhisper.weather.ui.settings.SETTINGS_ROUTE
import com.skywhisper.weather.ui.settings.SettingsScreen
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
        return fadeIn(tween(240))
    }
    val dir = if (to > from) 1 else -1
    return slideInHorizontally(
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        initialOffsetX = { fullWidth -> (fullWidth * 0.28f * dir).toInt() }
    ) + fadeIn(tween(240))
}

private fun tabExitTransition(fromRoute: String?, toRoute: String?): ExitTransition {
    val from = tabOrder(fromRoute)
    val to = tabOrder(toRoute)
    if (from == -1 || to == -1 || from == to) {
        return fadeOut(tween(200))
    }
    val dir = if (to > from) -1 else 1
    return slideOutHorizontally(
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        targetOffsetX = { fullWidth -> (fullWidth * 0.16f * dir).toInt() }
    ) + fadeOut(tween(200))
}

/**
 * 晴语天气根导航容器（负责人：成员 A）。
 *
 * 零闪屏 & 60fps 转场核心架构：
 * 1. 底层常驻 [WeatherBackdrop]（带 420ms 平滑调色），底部 Tab 左右滑入滑出时永不透出白色 Window 背景
 * 2. 提升 [weatherPagerState] 至根层，点击城市管理卡片前同步执行 requestScrollToPage，首帧即目标城市零闪跳
 * 3. 底部悬浮导航栏严格监听 [SharedTransitionLayout.isTransitionActive]，等胶囊完全展开落位后再丝滑浮现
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

    val context = LocalContext.current
    val settingsStore = remember(context) { AppSettingsStore(context) }
    val appSettings by settingsStore.settings.collectAsStateWithLifecycle()

    val weatherState by weatherViewModel.uiState.collectAsStateWithLifecycle()
    val cities = weatherState.cities

    // 提升 PagerState 至根容器，成为全 App 当前城市的唯一可信索引源
    val weatherPagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { cities.size.coerceAtLeast(1) }
    )

    val safeIndex = if (cities.isEmpty()) 0 else weatherPagerState.currentPage.coerceIn(0, cities.lastIndex)
    val activeCity = cities.getOrNull(safeIndex)
    val activeBundle = activeCity?.let { weatherState.bundles[it.cityId] }
    val activeCondition = activeBundle?.now?.condition ?: WeatherCondition.OVERCAST

    // 记录用于 sharedBounds 匹配的明确目标 cityId（进入城市管理与点击胶囊返回时瞬间锁定）
    var transitionCityId by remember { mutableStateOf("") }
    val resolvedSharedCityId = transitionCityId.ifBlank { activeCity?.cityId.orEmpty() }

    val topLevelRoutes = setOf(Routes.WEATHER, Routes.COMMUNITY, Routes.AI_ADVICE)

    SharedTransitionLayout(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1E293B)) // 深色安全兜底，彻底杜绝任何场景透白屏
    ) {
        val isSharedTransitionActive = this@SharedTransitionLayout.isTransitionActive
        val showBottomDock = (currentRoute in topLevelRoutes) && !isSharedTransitionActive

        Box(modifier = Modifier.fillMaxSize()) {
            // 底层常驻大气天空画布：
            // - 在天气页时由 WeatherScreen 内部渲染动态粒子与跨页插值，此处仅保留静态渐变托底杜绝白闪
            // - 在实景/AI/发布/登录页时由本层统一渲染动态气象粒子，实现跨 Tab 丝滑无断层
            WeatherBackdrop(
                condition = activeCondition,
                enableParticles = appSettings.enableParticles &&
                    !isSharedTransitionActive &&
                    currentRoute != Routes.WEATHER &&
                    currentRoute != Routes.CITY_MANAGE &&
                    currentRoute != Routes.CITY_SEARCH,
                animatePalette = true
            )

            NavHost(
                navController = navController,
                startDestination = Routes.WEATHER,
                modifier = Modifier.fillMaxSize()
            ) {
                // 1. 主天气页
                composable(
                    route = Routes.WEATHER,
                    enterTransition = {
                        if (initialState.destination.route == Routes.CITY_MANAGE) {
                            fadeIn(tween(240))
                        } else {
                            tabEnterTransition(initialState.destination.route, Routes.WEATHER)
                        }
                    },
                    exitTransition = {
                        if (targetState.destination.route == Routes.CITY_MANAGE) {
                            fadeOut(tween(200))
                        } else {
                            tabExitTransition(Routes.WEATHER, targetState.destination.route)
                        }
                    },
                    popEnterTransition = {
                        if (initialState.destination.route == Routes.CITY_MANAGE) {
                            fadeIn(tween(240))
                        } else {
                            tabEnterTransition(initialState.destination.route, Routes.WEATHER)
                        }
                    }
                ) {
                    WeatherScreen(
                        viewModel = weatherViewModel,
                        pagerState = weatherPagerState,
                        sharedCityId = resolvedSharedCityId,
                        settings = appSettings,
                        onOpenCityManage = {
                            transitionCityId = activeCity?.cityId.orEmpty()
                            navController.navigate(Routes.CITY_MANAGE)
                        },
                        onOpenSettings = { navController.navigate(SETTINGS_ROUTE) },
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

                // 2. 城市实景广场页
                composable(
                    route = Routes.COMMUNITY,
                    enterTransition = { tabEnterTransition(initialState.destination.route, Routes.COMMUNITY) },
                    exitTransition = { tabExitTransition(Routes.COMMUNITY, targetState.destination.route) },
                    popEnterTransition = { tabEnterTransition(initialState.destination.route, Routes.COMMUNITY) },
                    popExitTransition = { tabExitTransition(Routes.COMMUNITY, targetState.destination.route) }
                ) {
                    CommunityScreen(
                        viewModel = communityViewModel,
                        cities = cities,
                        currentCity = activeCity,
                        weatherCondition = activeCondition,
                        onSelectCityIndex = { index ->
                            weatherPagerState.requestScrollToPage(index)
                            cities.getOrNull(index)?.let { transitionCityId = it.cityId }
                        },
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
                    enterTransition = { tabEnterTransition(initialState.destination.route, Routes.AI_ADVICE) },
                    exitTransition = { tabExitTransition(Routes.AI_ADVICE, targetState.destination.route) },
                    popEnterTransition = { tabEnterTransition(initialState.destination.route, Routes.AI_ADVICE) },
                    popExitTransition = { tabExitTransition(Routes.AI_ADVICE, targetState.destination.route) }
                ) {
                    AiAdviceScreen(
                        viewModel = aiAdviceViewModel,
                        bundle = activeBundle,
                        weatherCondition = activeCondition,
                        useFahrenheit = appSettings.useFahrenheit
                    )
                }

                // 4. 城市管理页（点击卡片前先同步锁定 transitionCityId + Pager 页码，保证第 0 帧即展开目标城市）
                composable(
                    route = Routes.CITY_MANAGE,
                    enterTransition = { fadeIn(tween(240)) },
                    exitTransition = { fadeOut(tween(200)) },
                    popEnterTransition = { fadeIn(tween(220)) },
                    popExitTransition = { fadeOut(tween(200)) }
                ) {
                    CityManageScreen(
                        viewModel = cityViewModel,
                        useFahrenheit = appSettings.useFahrenheit,
                        onBack = {
                            transitionCityId = activeCity?.cityId.orEmpty()
                            navController.popBackStack()
                        },
                        onOpenSearch = { navController.navigate(Routes.CITY_SEARCH) },
                        onSelectCity = { index ->
                            cities.getOrNull(index)?.let { target ->
                                transitionCityId = target.cityId
                            }
                            weatherPagerState.requestScrollToPage(index)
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

                // 8. 轻量系统设置页（独立路由，零改动冻结契约）
                composable(
                    route = SETTINGS_ROUTE,
                    enterTransition = {
                        slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { it / 4 } + fadeIn(tween(220))
                    },
                    popExitTransition = {
                        slideOutHorizontally(tween(220)) { it / 4 } + fadeOut(tween(180))
                    }
                ) {
                    SettingsScreen(
                        settings = appSettings,
                        currentCityName = activeCity?.name ?: "北京",
                        onToggleFahrenheit = settingsStore::setUseFahrenheit,
                        onToggleParticles = settingsStore::setEnableParticles,
                        onToggleAlerts = settingsStore::setEnableAlertNotifications,
                        onSaveBackendUrl = settingsStore::updateBackendBaseUrl,
                        onResetBackendUrl = settingsStore::resetBackendBaseUrl,
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            // 悬浮毛玻璃胶囊底部导航栏（严格等胶囊展开完成后再轻盈浮现，退场瞬间让位不抢画面）
            AnimatedVisibility(
                visible = showBottomDock,
                enter = fadeIn(tween(220, delayMillis = 40)) +
                    slideInVertically(tween(260, delayMillis = 40, easing = FastOutSlowInEasing)) { it / 2 },
                exit = fadeOut(tween(90)),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                FloatingBottomDock(
                    currentRoute = currentRoute,
                    weatherCondition = activeCondition,
                    pageCount = cities.size,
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
