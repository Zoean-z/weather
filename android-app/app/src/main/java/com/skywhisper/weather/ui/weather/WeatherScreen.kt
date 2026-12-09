package com.skywhisper.weather.ui.weather

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.ui.layout.ContentScale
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
import com.skywhisper.weather.ui.settings.AppSettings
import com.skywhisper.weather.ui.settings.displayTemp
import com.skywhisper.weather.ui.settings.tempUnitSymbol
import com.skywhisper.weather.ui.theme.atmosphereFor
import com.skywhisper.weather.ui.theme.lerpAtmosphere
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.absoluteValue

/**
 * 晴语天气主页面（负责人：成员 A）。
 *
 * 60fps 转场专项优化：
 * - [pagerState] 提升至 SkyWhisperRoot 管理，从城市管理点击任意胶囊返回时第 0 帧即精准呈现目标城市
 * - sharedBounds 使用 ScaleToBounds 避免动画期间逐帧重排 7 个自定义 Canvas
 * - 转场进行期间暂缓粒子动画与网络刷新，确保展开/收缩全程满帧无卡顿
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun WeatherScreen(
    viewModel: WeatherViewModel,
    pagerState: PagerState,
    sharedCityId: String,
    settings: AppSettings,
    onOpenCityManage: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAiAdvice: () -> Unit,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val cities = uiState.cities
    var activeAlertDialog by remember { mutableStateOf<WeatherAlert?>(null) }

    if (cities.isEmpty()) {
        EmptyCityWeatherPlaceholder(onOpenCityManage = onOpenCityManage)
        return
    }

    val currentPage = pagerState.currentPage.coerceIn(0, cities.lastIndex)
    val isTransitionActive = sharedTransitionScope.isTransitionActive

    // 等胶囊转场完全停稳后再静默触发缓存检查刷新，避免转场中途 StateFlow 重组卡顿
    LaunchedEffect(pagerState.settledPage, isTransitionActive) {
        if (!isTransitionActive) {
            delay(380)
            val city = cities.getOrNull(pagerState.settledPage.coerceIn(0, cities.lastIndex)) ?: return@LaunchedEffect
            viewModel.refreshCity(city.cityId, forceRefresh = false)
        }
    }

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

    with(sharedTransitionScope) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .sharedBounds(
                    sharedContentState = rememberSharedContentState(key = "city_card_$sharedCityId"),
                    animatedVisibilityScope = animatedVisibilityScope,
                    boundsTransform = { _, _ ->
                        tween(durationMillis = 360, easing = FastOutSlowInEasing)
                    },
                    resizeMode = SharedTransitionScope.ResizeMode.ScaleToBounds(
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter
                    ),
                    clipInOverlayDuringTransition = OverlayClip(RoundedCornerShape(20.dp))
                )
        ) {
            // 底层动态气象背景（转场期间或省电模式下暂停粒子）
            WeatherBackdrop(
                condition = currentCondition,
                atmosphere = blendedAtmosphere,
                enableParticles = settings.enableParticles && !isTransitionActive
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                // 统一对齐顶部导航栏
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

                    GlassCircleButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "系统设置",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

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

                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 1,
                    modifier = Modifier.weight(1f)
                ) { pageIndex ->
                    val city = cities.getOrNull(pageIndex) ?: return@HorizontalPager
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
                                useFahrenheit = settings.useFahrenheit,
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
    }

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

@Composable
private fun CityWeatherContent(
    bundle: WeatherBundle,
    advice: AiAdvice?,
    useFahrenheit: Boolean,
    onAlertClick: (WeatherAlert) -> Unit,
    onTipClick: () -> Unit
) {
    val now = bundle.now ?: return
    val today = bundle.daily.firstOrNull()
    val scrollState = rememberScrollState()
    val unit = tempUnitSymbol(useFahrenheit)

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isCompact = maxWidth < 380.dp
        val heroTempSize = when {
            maxWidth < 360.dp -> 98.sp
            maxWidth < 420.dp -> 114.sp
            else -> 124.sp
        }
        val horizontalPad = if (isCompact) 14.dp else 18.dp

        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = horizontalPad)
                .padding(bottom = 124.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 左上角竖向堆叠迷你状态胶囊（参考旗舰气象排版，清晰不拥挤）
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.Start
            ) {
                now.aqi?.let { aqi ->
                    GlassPill(contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                        Text(
                            text = "AQI  $aqi · ${now.aqiCategory.orEmpty()}",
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
                            text = "UV  $uvText",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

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

            Spacer(modifier = Modifier.height(if (isCompact) 22.dp else 32.dp))

            // 天气状况与今日温度区间
            Text(
                text = buildString {
                    append(now.text)
                    if (today != null) {
                        append("  ${displayTemp(today.tempMin, useFahrenheit)} ~ ${displayTemp(today.tempMax, useFahrenheit)}$unit")
                    }
                },
                color = Color.White.copy(alpha = 0.94f),
                fontSize = 16.sp,
                fontWeight = FontWeight.Normal
            )

            Spacer(modifier = Modifier.height(2.dp))

            // 旗舰超大号居中温度 + 右侧单位与体感温度
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "${displayTemp(now.temp, useFahrenheit)}",
                    color = Color.White,
                    fontSize = heroTempSize,
                    lineHeight = heroTempSize,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = (-3).sp
                )
                Column(
                    modifier = Modifier.padding(start = 6.dp, top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = unit,
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Light
                    )
                    Column {
                        Text(
                            text = "体感",
                            color = Color.White.copy(alpha = 0.70f),
                            fontSize = 11.sp
                        )
                        Text(
                            text = "${displayTemp(now.feelsLike, useFahrenheit)}$unit",
                            color = Color.White.copy(alpha = 0.88f),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (isCompact) 24.dp else 32.dp))

            val tipText = advice?.summary
                ?: if (now.humidity >= 75) "湿度较高，请注意防潮通风并携带雨具"
                else "当前${now.text}${displayTemp(now.temp, useFahrenheit)}$unit，点击查看 AI 穿衣与出行建议"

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

            Spacer(modifier = Modifier.height(18.dp))

            HourlyTrendChart(
                hourly = bundle.hourly,
                sunsetTime = today?.sunset,
                useFahrenheit = useFahrenheit
            )

            Spacer(modifier = Modifier.height(14.dp))

            DailyForecastCard(
                daily = bundle.daily,
                useFahrenheit = useFahrenheit
            )

            Spacer(modifier = Modifier.height(14.dp))

            BentoMetricGrid(
                now = now,
                today = today,
                useFahrenheit = useFahrenheit
            )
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
