package com.skywhisper.weather.ui.city

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import kotlinx.coroutines.launch

/**
 * 城市管理页面（负责人：成员 A）。
 *
 * 视觉对齐参考图 1：
 * - 浅灰高级画布（#F4F6F9）+ 悬浮圆形返回键 + 右上角 `+` / 编辑胶囊
 * - 圆角搜索入口条
 * - 每张城市卡片自带对应实时天气的动态大气滤镜（[WeatherBackdrop] 缩略模式）
 * - 支持点击切换展开回首页、左滑删除、编辑模式一键设默认/删除
 */
@Composable
fun CityManageScreen(
    viewModel: CityViewModel,
    onBack: () -> Unit,
    onOpenSearch: () -> Unit,
    onSelectCity: (Int) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var editMode by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        containerColor = Color(0xFFF4F6F9),
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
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
                // 顶部栏
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            modifier = Modifier.size(40.dp),
                            shape = CircleShape,
                            color = Color.White,
                            shadowElevation = 2.dp
                        ) {
                            IconButton(onClick = onBack) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "返回",
                                    tint = Color(0xFF1E293B)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "城市管理",
                            color = Color(0xFF0F172A),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // 右上角 `+` 与编辑胶囊
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White,
                        shadowElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = onOpenSearch, modifier = Modifier.size(38.dp)) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "添加城市",
                                    tint = Color(0xFF1E293B)
                                )
                            }
                            IconButton(
                                onClick = { editMode = !editMode },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    imageVector = if (editMode) Icons.Rounded.Check else Icons.Rounded.Edit,
                                    contentDescription = if (editMode) "完成" else "编辑",
                                    tint = if (editMode) Color(0xFF2563EB) else Color(0xFF1E293B)
                                )
                            }
                        }
                    }
                }

                // 圆角搜索入口条
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onOpenSearch),
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White,
                    shadowElevation = 1.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "搜索",
                            tint = Color(0xFF64748B),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "搜索城市名称（如：广州、杭州、西安）",
                            color = Color(0xFF94A3B8),
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 大气天气滤镜城市卡片列表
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

                        val dismissState = rememberSwipeToDismissBoxState(
                            confirmValueChange = { value ->
                                if (value == SwipeToDismissBoxValue.EndToStart && canDelete) {
                                    viewModel.deleteCity(city.cityId)
                                    scope.launch {
                                        snackbarHostState.showSnackbar("已移除 ${city.name}")
                                    }
                                    true
                                } else {
                                    if (value == SwipeToDismissBoxValue.EndToStart && !canDelete) {
                                        scope.launch { snackbarHostState.showSnackbar("至少保留 1 个关注城市") }
                                    }
                                    false
                                }
                            }
                        )

                        SwipeToDismissBox(
                            state = dismissState,
                            enableDismissFromStartToEnd = false,
                            backgroundContent = {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(Color(0xFFEF4444))
                                        .padding(horizontal = 24.dp),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "删除",
                                        tint = Color.White,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                        ) {
                            AtmosphericCityCard(
                                city = city,
                                bundle = bundle,
                                editMode = editMode,
                                canDelete = canDelete,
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
                                    } else {
                                        scope.launch { snackbarHostState.showSnackbar("至少保留 1 个关注城市") }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AtmosphericCityCard(
    city: City,
    bundle: WeatherBundle?,
    editMode: Boolean,
    canDelete: Boolean,
    onClick: () -> Unit,
    onSetDefault: () -> Unit,
    onDelete: () -> Unit
) {
    val now = bundle?.now
    val today = bundle?.daily?.firstOrNull()
    val condition = now?.condition ?: WeatherCondition.CLOUDY

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(104.dp)
            .bouncyClickable(pressedScale = 0.97f, onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 3.dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // 每张卡片独立渲染与自身实时天气匹配的缩略大气滤镜
            WeatherBackdrop(
                condition = condition,
                enableParticles = true,
                compactMode = true
            )

            // 右上角默认城市角标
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
                    Text(
                        text = buildString {
                            append(now?.text ?: "加载中")
                            if (today != null) {
                                append("  ${today.tempMin} ~ ${today.tempMax}°C")
                            }
                        },
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // 右侧超大温度或编辑操作按钮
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
                        text = now?.let { "${it.temp}°C" } ?: "--°",
                        color = Color.White,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Light
                    )
                }
            }
        }
    }
}
