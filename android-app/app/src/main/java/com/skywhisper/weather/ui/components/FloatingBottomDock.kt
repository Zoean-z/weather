package com.skywhisper.weather.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skywhisper.weather.model.WeatherCondition
import com.skywhisper.weather.ui.navigation.Routes
import com.skywhisper.weather.ui.theme.atmosphereFor

private data class DockTabItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val dockTabs = listOf(
    DockTabItem(Routes.WEATHER, "天气", Icons.Rounded.WbSunny),
    DockTabItem(Routes.COMMUNITY, "实景", Icons.Rounded.PhotoCamera),
    DockTabItem(Routes.AI_ADVICE, "AI建议", Icons.Rounded.AutoAwesome)
)

/**
 * 液态磨砂玻璃胶囊底部导航栏（负责人：成员 A）。
 *
 * 视觉与兼容性设计：
 * - 底层吸收当前天气的环境色并仅对内部光晕折射层启用模糊（Android 12+ 使用原生 RenderEffect 模糊，
 *   Android 11 API 30 自动回退为多层柔光渐变），前景图标与文字始终锐利清晰
 * - 外圈采用三段高光玻璃描边（顶部高光 0.56 -> 侧边 0.22 -> 底部反光 0.14）
 * - 选中态滑块采用带微边框的“玻璃液滴”造型，随 Tab 切换平滑弹性滑移
 */
@Composable
fun FloatingBottomDock(
    currentRoute: String,
    weatherCondition: WeatherCondition = WeatherCondition.OVERCAST,
    pageCount: Int = 0,
    currentPage: Int = 0,
    onSelectRoute: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedIndex = dockTabs.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)
    val atmosphere = atmosphereFor(weatherCondition)

    val ambientTint by animateColorAsState(
        targetValue = atmosphere.skyMid,
        animationSpec = tween(420),
        label = "dock_ambient"
    )
    val ambientGlow by animateColorAsState(
        targetValue = atmosphere.filterGlow,
        animationSpec = tween(420),
        label = "dock_glow"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 多城市分页指示点（仅在天气首页且关注城市 >= 2 时展示）
        if (currentRoute == Routes.WEATHER && pageCount > 1) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                repeat(pageCount) { idx ->
                    val active = idx == currentPage
                    val dotWidth by animateDpAsState(
                        targetValue = if (active) 16.dp else 6.dp,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "dot_w"
                    )
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(dotWidth)
                            .clip(CircleShape)
                            .background(
                                if (active) Color.White else Color.White.copy(alpha = 0.42f)
                            )
                    )
                }
            }
        }

        val capsuleShape = RoundedCornerShape(999.dp)

        Surface(
            modifier = Modifier
                .widthIn(max = 316.dp)
                .fillMaxWidth()
                .height(62.dp),
            shape = capsuleShape,
            color = Color.Transparent,
            shadowElevation = 14.dp,
            border = BorderStroke(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.56f),
                        Color.White.copy(alpha = 0.22f),
                        Color.White.copy(alpha = 0.14f)
                    )
                )
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(capsuleShape)
            ) {
                // 第 1 层：磨砂玻璃底层（仅模糊背景折射光斑，绝不模糊前景图标与文字）
                val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Modifier.blur(radius = 18.dp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
                } else {
                    Modifier
                }

                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .then(blurModifier)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFF0F172A).copy(alpha = 0.46f),
                                    ambientTint.copy(alpha = 0.34f),
                                    Color(0xFF0F172A).copy(alpha = 0.54f)
                                )
                            )
                        )
                ) {
                    // 顶部光学折射漫反射光带
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp)
                            .align(Alignment.TopCenter)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.14f),
                                        ambientGlow.copy(alpha = 0.36f),
                                        Color.White.copy(alpha = 0.14f)
                                    )
                                )
                            )
                    )
                }

                // 第 2 层：极薄玻璃内壁高光膜（增强通透立体层次）
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.20f),
                                    Color.White.copy(alpha = 0.04f),
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.06f)
                                )
                            )
                        )
                )

                // 第 3 层：滑动液态玻璃透镜 + 锐利前景 Tab 图标文字
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp, vertical = 5.dp)
                ) {
                    val tabWidth = maxWidth / dockTabs.size
                    val indicatorOffset by animateDpAsState(
                        targetValue = tabWidth * selectedIndex,
                        animationSpec = spring(
                            dampingRatio = 0.80f,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "dock_indicator"
                    )

                    // 液态玻璃选中态透镜滑块
                    Box(
                        modifier = Modifier
                            .offset(x = indicatorOffset)
                            .width(tabWidth)
                            .fillMaxHeight()
                            .clip(capsuleShape)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.34f),
                                        Color.White.copy(alpha = 0.16f)
                                    )
                                )
                            )
                            .border(
                                width = 0.75.dp,
                                brush = Brush.verticalGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.55f),
                                        Color.White.copy(alpha = 0.12f)
                                    )
                                ),
                                shape = capsuleShape
                            )
                    )

                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        dockTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            val contentColor by animateColorAsState(
                                targetValue = if (selected) Color.White else Color.White.copy(alpha = 0.66f),
                                label = "tab_color"
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(capsuleShape)
                                    .bouncyClickable(pressedScale = 0.92f) { onSelectRoute(tab.route) },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    tint = contentColor,
                                    modifier = Modifier.size(21.dp)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = tab.label,
                                    color = contentColor,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
