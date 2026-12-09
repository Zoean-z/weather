package com.skywhisper.weather.ui.weather

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.skywhisper.weather.model.AiAdvice
import com.skywhisper.weather.model.WeatherAlert
import com.skywhisper.weather.model.WeatherBundle
import com.skywhisper.weather.model.WeatherCondition
import com.skywhisper.weather.ui.components.BentoMetricGrid
import com.skywhisper.weather.ui.components.DailyForecastCard
import com.skywhisper.weather.ui.components.GlassCircleButton
import com.skywhisper.weather.ui.components.GlassPill
import com.skywhisper.weather.ui.components.HourlyTrendChart
import com.skywhisper.weather.ui.components.WeatherBackdrop
import com.skywhisper.weather.ui.theme.atmosphereFor
import com.skywhisper.weather.ui.theme.lerpAtmosphere
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.absoluteValue

/**
 * 晴语天气主页面（负责人：成员 A）。
 *
 * 核心特性：
 * 1. 多城市 HorizontalPager 滑动切换 + 视差景深缩放动效
 * 2. 跨城市滑动时背景渐变与气象滤镜实时插值平滑融变（lerpAtmosphere）
 * 3. 支持下拉刷新、离线缓存横幅、极端天气预警弹窗、可横向滑动 24h 曲线与 2x2 Bento 仪表盘
 * 4. 基于 BoxWithConstraints 适配紧凑屏（<380dp）、常规屏与宽屏平板
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherScreen(
    viewModel: WeatherViewModel,
    selectedCityIndex: Int,
    onCityIndexChanged: (Int) -> Unit,
    onOpenCityManage: () -> Unit,
    onOpenAiAdvice: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val cities = uiState.cities
    var activeAlertDialog by remember { mutableStateOf<WeatherAlert?>(null) }

    if (cities.isEmpty()) {
        EmptyCityWeatherPlaceholder(onOpenCityManage = onOpenCityManage)
        return
    }

    val safeInitial = selectedCityIndex.coerceIn(0, cities.lastIndex)
    val pagerState = rememberPagerState(initialPage = safeInitial, pageCount = { cities.size })

    // 当用户在城市管理页点选其他城市返回时，平滑滚动到目标城市
    LaunchedEffect(selectedCityIndex, cities.size) {
        val target = selectedCityIndex.coerceIn(0, cities.lastIndex)
        if (pagerState.currentPage != target) {
            pagerState.animateScrollToPage(target)
        }
    }

    // 同步当前所在页码给全局状态（让实景页、AI 建议页与底部指示点联动）
    LaunchedEffect(pagerState.currentPage) {
        onCityIndexChanged(pagerState.currentPage)
        val currentCity = cities.getOrNull(pagerState.currentPage) ?: return@LaunchedEffect
        viewModel.refreshCity(currentCity.cityId, forceRefresh = false)
    }

    // 实时计算滑动过程中的跨城市天空滤镜插值
    val currentPage = pagerState.currentPage.coerceIn(0, cities.lastIndex)
    val offsetFraction = pagerState.currentPageOffsetFraction
    val currentCondition = uiState.bundles[cities[currentPage].cityId]?.now?.condition ?: WeatherCondition.SUNNY
    val targetPage = when {
        offsetFraction > 0f -> (currentPage + 1).coerceAtMost(cities.lastIndex)
        offsetFraction < 0f -> (currentPage - 1).coerceAtLeast(0)
        else -> currentPage
    }
    val targetCondition = uiState.bundles[cities[targetPage].cityId]?.now?.condition ?: currentCondition
    val blendedAtmosphere = lerpAtmosphere(
        start = atmosphereFor(currentCondition),
        stop = atmosphereFor(targetCondition),
        fraction = offsetFraction.absoluteValue
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // 底层全屏动态气象滤镜与粒子背景
        WeatherBackdrop(
            condition = currentCondition,
            atmosphere = blendedAtmosphere,
            enableParticles = true
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // 顶部悬浮玻璃态导航栏
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassCircleButton(onClick = onOpenCityManage) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                        contentDescription = "城市管理",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }

                AnimatedContent(
                    targetState = cities[currentPage].name,
                    transitionSpec = {
                        (fadeIn() + slideInVertically { it / 3 }) togetherWith
                            (fadeOut() + slideOutVertically { -it / 3 })
                    },
                    label = "city_title"
                ) { cityName ->
                    Text(
                        text = cityName,
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                GlassCircleButton(
                    onClick = { viewModel.refreshCity(cities[currentPage].cityId, forceRefresh = true) }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "刷新天气",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // 离线模式横幅（断网时显示）
            AnimatedVisibility(visible = uiState.isOffline) {
                val updatedAt = uiState.bundles[cities[currentPage].cityId]?.now?.updatedAt
                val timeText = remember(updatedAt) {
                    if (updatedAt != null) {
                        SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(updatedAt))
                    } else "未知"
                }
                GlassPill(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    backgroundColor = Color(0xFFD97706).copy(alpha = 0.78f),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.CloudOff,
                            contentDescription = "离线",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "离线模式 · 上次更新 $timeText",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // 多城市 HorizontalPager + 视差景深缩放
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f)
            ) { pageIndex ->
                val city = cities[pageIndex]
                val bundle = uiState.bundles[city.cityId]
                val advice = uiState.adviceMap[city.cityId]
                val pageOffset = ((pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction).absoluteValue

                PullToRefreshBox(
                    isRefreshing = uiState.isRefreshing,
                    onRefresh = { viewModel.refreshCity(city.cityId, forceRefresh = true) },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val scale = 1f - (pageOffset.coerceIn(0f, 1f) * 0.06f)
                            scaleX = scale
                            scaleY = scale
                            alpha = 1f - (pageOffset.coerceIn(0f, 1f) * 0.35f)
                        }
                ) {
                    if (bundle?.now != null) {
                        CityWeatherContent(
                            bundle = bundle,
                            advice = advice,
                            onAlertClick = { activeAlertDialog = it },
                            onTipClick = onOpenAiAdvice
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("正在加载 ${city.name} 天气...", color = Color.White)
                        }
                    }
                }
            }
        }
    }

    // 极端天气预警详情弹窗
    activeAlertDialog?.let { alert ->
        AlertDialog(
            onDismissRequest = { activeAlertDialog = null },
            icon = { Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = Color(0xFFF59E0B)) },
            title = { Text(text = alert.title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold) },
            text = { Text(text = alert.text, fontSize = 14.sp, lineHeight = 22.sp) },
            confirmButton = {
                TextButton(onClick = { activeAlertDialog = null }) {
                    Text("我知道了")
                }
            }
        )
    }
}

/**
 * 单个城市天气内容滚动区（支持多分辨率自适应排版）。
 */
@Composable
private fun CityWeatherContent(
    bundle: WeatherBundle,
    advice: AiAdvice?,
    onAlertClick: (WeatherAlert) -> Unit,
    onTipClick: () -> Unit
) {
    val now = bundle.now ?: return
    val today = bundle.daily.firstOrNull()
    val scrollState = rememberScrollState()

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isCompact = maxWidth < 380.dp
        val heroTempSize = when {
            maxWidth < 360.dp -> 68.sp
            maxWidth < 420.dp -> 84.sp
            else -> 94.sp
        }
        val horizontalPad = if (isCompact) 14.dp else 18.dp

        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = horizontalPad)
                .padding(bottom = 120.dp), // 为底部悬浮胶囊预留安全区，绝不遮挡内容
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 左上角迷你状态胶囊（AQI & UV）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                now.aqi?.let { aqi ->
                    GlassPill(contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                        Text(
                            text = "AQI $aqi ${now.aqiCategory.orEmpty()}",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                today?.let { d ->
                    val uvText = when {
                        d.uvIndex <= 2 -> "最弱"
                        d.uvIndex <= 4 -> "弱"
                        d.uvIndex <= 6 -> "中等"
                        else -> "强"
                    }
                    GlassPill(contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                        Text(
                            text = "UV $uvText",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // 极端天气预警卡片（存在预警时醒目展示）
            bundle.alerts.firstOrNull()?.let { alert ->
                Spacer(modifier = Modifier.height(10.dp))
                GlassPill(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = Color(0xFFEA580C).copy(alpha = 0.65f),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    onClick = { onAlertClick(alert) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = "预警",
                            tint = Color(0xFFFDE047),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = alert.title,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (isCompact) 18.dp else 28.dp))

            // 天气状况与今日温度区间
            Text(
                text = buildString {
                    append(now.text)
                    if (today != null) {
                        append("  ${today.tempMin}° ~ ${today.tempMax}°C")
                    }
                },
                color = Color.White.copy(alpha = 0.92f),
                fontSize = 15.sp,
                fontWeight = FontWeight.Normal
            )

            // 超大号主温度 + 右侧体感温度
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "${now.temp}",
                    color = Color.White,
                    fontSize = heroTempSize,
                    fontWeight = FontWeight.Light,
                    letterSpacing = (-2).sp
                )
                Column(
                    modifier = Modifier.padding(start = 4.dp, top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "°C",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Light
                    )
                    Text(
                        text = "体感 ${now.feelsLike}°",
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // AI 一句话贴心提示胶囊（点击直达 AI 智能建议页）
            val tipText = advice?.summary
                ?: if (now.humidity >= 75) "湿度较高，请注意防潮通风并携带雨具"
                else "当前${now.text}${now.temp}℃，点击查看 AI 穿衣与出行建议"

            GlassPill(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                onClick = onTipClick
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "AI建议",
                        tint = Color(0xFFFDE047),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = tipText,
                        color = Color.White.copy(alpha = 0.94f),
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 可横向滑动的 24 小时温度趋势曲线
            HourlyTrendChart(
                hourly = bundle.hourly,
                sunsetTime = today?.sunset
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 未来 7 天预报卡片
            DailyForecastCard(daily = bundle.daily)

            Spacer(modifier = Modifier.height(14.dp))

            // 下滑 2x2 Bento 多维气象仪表盘
            BentoMetricGrid(now = now, today = today)
        }
    }
}

@Composable
private fun EmptyCityWeatherPlaceholder(onOpenCityManage: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize()) {
        WeatherBackdrop(condition = WeatherCondition.SUNNY)
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "尚未添加关注城市",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "添加一个城市，即刻查看实时天气、趋势曲线与 AI 建议",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(onClick = onOpenCityManage) {
                Text("前往添加城市")
            }
        }
    }
}
