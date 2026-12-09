package com.skywhisper.weather.ui.community

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.skywhisper.weather.model.City
import com.skywhisper.weather.model.LivePhoto
import com.skywhisper.weather.model.WeatherCondition
import com.skywhisper.weather.ui.components.GlassCircleButton
import com.skywhisper.weather.ui.components.GlassPill
import com.skywhisper.weather.ui.components.WeatherBackdrop
import com.skywhisper.weather.ui.components.bouncyClickable

/**
 * 城市实景共享广场页面（负责人：成员 A）。
 *
 * 精修升级：
 * - 与天气首页完全统一的动态大气气象背景（叠加柔和深色雾层衬托照片与玻璃卡）
 * - `+ 拍实景` 移至顶部右上角玻璃亮蓝胶囊，彻底避免与底部悬浮导航栏重叠
 * - 顶部栏高度与按钮尺寸（40dp / padding 16dp, 10dp）与全 App 像素级对齐
 */
@Composable
fun CommunityScreen(
    viewModel: CommunityViewModel,
    cities: List<City>,
    currentCity: City?,
    weatherCondition: WeatherCondition,
    onSelectCityIndex: (Int) -> Unit,
    onOpenUpload: (City) -> Unit,
    onOpenAuth: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activeCity = currentCity ?: cities.firstOrNull()
    var cityMenuExpanded by remember { mutableStateOf(false) }
    var previewPhoto by remember { mutableStateOf<LivePhoto?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(activeCity?.cityId) {
        activeCity?.let { viewModel.loadPhotos(it.cityId) }
    }

    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 统一大气气象背景 + 柔和雾面压暗层
        WeatherBackdrop(condition = weatherCondition, enableParticles = true)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0F172A).copy(alpha = 0.16f))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // 统一对齐顶部栏：左侧城市切换胶囊，右侧「+ 拍实景」+ 账号 + 刷新
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    GlassPill(
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                        onClick = { cityMenuExpanded = true }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${activeCity?.name ?: "城市"} 实景",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "切换城市",
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = cityMenuExpanded,
                        onDismissRequest = { cityMenuExpanded = false }
                    ) {
                        cities.forEachIndexed { idx, city ->
                            DropdownMenuItem(
                                text = { Text("${city.name} · ${city.adm1}") },
                                onClick = {
                                    cityMenuExpanded = false
                                    onSelectCityIndex(idx)
                                }
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 移至右上角的精致「+ 拍实景」胶囊
                    if (activeCity != null) {
                        Surface(
                            modifier = Modifier
                                .height(40.dp)
                                .bouncyClickable(pressedScale = 0.94f) {
                                    if (uiState.currentUser == null) onOpenAuth()
                                    else onOpenUpload(activeCity)
                                },
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Transparent,
                            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                Color(0xFF38BDF8).copy(alpha = 0.85f),
                                                Color(0xFF2563EB).copy(alpha = 0.85f)
                                            )
                                        )
                                    )
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "拍实景",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "拍实景",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    GlassCircleButton(onClick = onOpenAuth) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = "账号",
                            tint = if (uiState.currentUser != null) Color(0xFFBAE6FD) else Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    GlassCircleButton(
                        onClick = { activeCity?.let { viewModel.loadPhotos(it.cityId) } }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "刷新",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (uiState.isLoading && uiState.photos.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color.White)
                }
            } else if (uiState.photos.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "暂无该城市实景，点击右上角「+ 拍实景」分享此刻天空吧！",
                        color = Color.White.copy(alpha = 0.82f),
                        fontSize = 14.sp
                    )
                }
            } else {
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Adaptive(minSize = 165.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 14.dp,
                        end = 14.dp,
                        top = 6.dp,
                        bottom = 120.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalItemSpacing = 12.dp
                ) {
                    items(uiState.photos, key = { it.id }) { photo ->
                        GlassLivePhotoCard(
                            photo = photo,
                            isOwner = uiState.currentUser?.userId == photo.authorId,
                            onImageClick = { previewPhoto = photo },
                            onLikeClick = {
                                if (uiState.currentUser == null) onOpenAuth()
                                else viewModel.toggleLike(photo.id)
                            },
                            onDeleteClick = { viewModel.deletePhoto(photo.id) }
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 98.dp)
        )
    }

    previewPhoto?.let { photo ->
        Dialog(
            onDismissRequest = { previewPhoto = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.92f))
                    .clickable { previewPhoto = null }
            ) {
                AsyncImage(
                    model = photo.imageUrl,
                    contentDescription = photo.description,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.Center)
                )
                IconButton(
                    onClick = { previewPhoto = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(16.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "关闭", tint = Color.White)
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(20.dp)
                ) {
                    Text(
                        text = "${photo.cityName} · ${photo.weatherTag} ${photo.tempSnapshot}",
                        color = Color(0xFF7DD3FC),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = photo.description, color = Color.White, fontSize = 15.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${photo.authorNickname} · ${formatRelativeTime(photo.createdAt)}",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassLivePhotoCard(
    photo: LivePhoto,
    isOwner: Boolean,
    onImageClick: () -> Unit,
    onLikeClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val ratio = remember(photo.id) { if (photo.id % 2L == 0L) 0.86f else 0.76f }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White.copy(alpha = 0.16f),
        border = BorderStroke(
            0.8.dp,
            Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.36f), Color.White.copy(alpha = 0.10f))
            )
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(ratio)
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                    .background(Color.White.copy(alpha = 0.12f))
                    .clickable(onClick = onImageClick)
            ) {
                AsyncImage(
                    model = photo.imageUrl,
                    contentDescription = photo.description,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xFF0F172A).copy(alpha = 0.48f),
                    border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.30f))
                ) {
                    Text(
                        text = "${photo.weatherTag} ${photo.tempSnapshot}",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                if (isOwner) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(28.dp)
                            .clickable(onClick = onDeleteClick),
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.45f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "删除",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Column(modifier = Modifier.padding(11.dp)) {
                Text(
                    text = photo.description,
                    color = Color.White,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${photo.authorNickname} · ${formatRelativeTime(photo.createdAt)}",
                        color = Color.White.copy(alpha = 0.68f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.bouncyClickable(pressedScale = 0.85f, onClick = onLikeClick)
                    ) {
                        Icon(
                            imageVector = if (photo.isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "点赞",
                            tint = if (photo.isLiked) Color(0xFFFB7185) else Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "${photo.likeCount}",
                            color = if (photo.isLiked) Color(0xFFFB7185) else Color.White.copy(alpha = 0.82f),
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

private fun formatRelativeTime(epochMs: Long): String {
    val diffSec = ((System.currentTimeMillis() - epochMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60 -> "刚刚"
        diffSec < 3600 -> "${diffSec / 60}分钟前"
        diffSec < 86400 -> "${diffSec / 3600}小时前"
        else -> "${diffSec / 86400}天前"
    }
}
