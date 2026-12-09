package com.skywhisper.weather.ui.city

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.skywhisper.weather.model.City
import com.skywhisper.weather.model.WeatherBundle
import com.skywhisper.weather.model.WeatherCondition
import com.skywhisper.weather.ui.components.WeatherBackdrop
import com.skywhisper.weather.ui.components.bouncyClickable
import com.skywhisper.weather.ui.settings.displayTemp
import com.skywhisper.weather.ui.settings.tempUnitSymbol
import kotlinx.coroutines.launch

/**
 * 城市管理页面（负责人：成员 A）。
 *
 * 精修升级：
 * - 底色采用柔和不刺眼的冷雾灰白渐变（#E4E9F0 -> #D8E0EA）
 * - 修复双重 statusBarsPadding，顶部返回与编辑胶囊与全 App 像素级对齐
 * - 移除卡片左滑删除，所有删除与设为默认操作统一收敛于编辑模式
 * - 每张城市胶囊绑定 SharedTransitionScope.sharedBounds("city_card_${city.cityId}")，
 *   实现“点击胶囊展开撑满全屏 / 从首页返回收缩成胶囊落位”的旗舰级动效
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun CityManageScreen(
    viewModel: CityViewModel,
    useFahrenheit: Boolean = false,
    onBack: () -> Unit,
    onOpenSearch: () -> Unit,
    onSelectCity: (Int) -> Unit,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var editMode by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFE5EAF1), Color(0xFFDCE3EC), Color(0xFFD6DEE9))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            // 与天气首页/实景页/AI页像素级对齐的顶部栏（vertical = 10.dp，按钮 40.dp）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        modifier = Modifier.size(40.dp),
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.72f),
                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.9f))
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "返回",
                                tint = Color(0xFF1E293B),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "城市管理",
                        color = Color(0xFF1E293B),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // 右上角 `+` 与编辑胶囊
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.72f),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.9f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onOpenSearch, modifier = Modifier.size(40.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "添加城市",
                                tint = Color(0xFF1E293B),
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        IconButton(
                            onClick = { editMode = !editMode },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = if (editMode) Icons.Rounded.Check else Icons.Rounded.Edit,
                                contentDescription = if (editMode) "完成" else "编辑",
                                tint = if (editMode) Color(0xFF2563EB) else Color(0xFF1E293B),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            // 柔和雾白搜索入口条
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onOpenSearch),
                shape = RoundedCornerShape(999.dp),
                color = Color.White.copy(alpha = 0.68f),
                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.85f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "搜索",
                        tint = Color(0xFF64748B),
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "搜索城市名称（如：广州、杭州、西安）",
                        color = Color(0xFF64748B),
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 大气天气滤镜城市胶囊列表（无滑动删除，仅点击展开或编辑模式操作）
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                itemsIndexed(
                    items = uiState.savedCities,
                    key = { _, city -> city.cityId }
                ) { index, city ->
                    val bundle = uiState.previews[city.cityId]
                    val canDelete = uiState.savedCities.size > 1

                    AtmosphericCityCard(
                        city = city,
                        bundle = bundle,
                        useFahrenheit = useFahrenheit,
                        editMode = editMode,
                        canDelete = canDelete,
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                        onClick = {
                            if (!editMode) onSelectCity(index)
                        },
                        onSetDefault = {
                            viewModel.setDefaultCity(city.cityId)
                            scope.launch {
                                snackbarHostState.showSnackbar("已将 ${city.name} 设为默认城市")
                            }
                        },
                        onDelete = {
                            if (canDelete) {
                                viewModel.deleteCity(city.cityId)
                                scope.launch { snackbarHostState.showSnackbar("已移除 ${city.name}") }
                            } else {
                                scope.launch { snackbarHostState.showSnackbar("至少保留 1 个关注城市") }
                            }
                        }
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp)
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun AtmosphericCityCard(
    city: City,
    bundle: WeatherBundle?,
    useFahrenheit: Boolean,
    editMode: Boolean,
    canDelete: Boolean,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onClick: () -> Unit,
    onSetDefault: () -> Unit,
    onDelete: () -> Unit
) {
    val now = bundle?.now
    val today = bundle?.daily?.firstOrNull()
    val condition = now?.condition ?: WeatherCondition.CLOUDY

    with(sharedTransitionScope) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .sharedBounds(
                    sharedContentState = rememberSharedContentState(key = "city_card_${city.cityId}"),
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
                .bouncyClickable(pressedScale = 0.97f, onClick = onClick),
            shape = RoundedCornerShape(20.dp),
            shadowElevation = 3.dp
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // 缩略卡片使用高性能静态大气渐变滤镜，彻底避免多卡并行 Canvas 争抢转场帧率
                WeatherBackdrop(
                    condition = condition,
                    enableParticles = false,
                    compactMode = true
                )

                if (city.isDefault) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 8.dp, end = 12.dp),
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.24f)
                    ) {
                        Text(
                            text = "默认城市",
                            color = Color(0xFFFDE047),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = city.name,
                                color = Color.White,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (city.isDefault) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = "默认",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        val unit = tempUnitSymbol(useFahrenheit)
                        Text(
                            text = buildString {
                                append(now?.text ?: "加载中")
                                if (today != null) {
                                    append("  ${displayTemp(today.tempMin, useFahrenheit)} ~ ${displayTemp(today.tempMax, useFahrenheit)}$unit")
                                }
                            },
                            color = Color.White.copy(alpha = 0.88f),
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AnimatedVisibility(visible = editMode) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (!city.isDefault) {
                                    IconButton(onClick = onSetDefault) {
                                        Icon(
                                            imageVector = Icons.Rounded.PushPin,
                                            contentDescription = "设为默认",
                                            tint = Color.White
                                        )
                                    }
                                }
                                if (canDelete) {
                                    IconButton(onClick = onDelete) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "删除",
                                            tint = Color(0xFFFCA5A5)
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = now?.let { "${displayTemp(it.temp, useFahrenheit)}${tempUnitSymbol(useFahrenheit)}" } ?: "--°",
                            color = Color.White,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.Light
                        )
                    }
                }
            }
        }
    }
}
