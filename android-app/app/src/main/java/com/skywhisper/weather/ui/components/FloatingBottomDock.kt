package com.skywhisper.weather.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skywhisper.weather.ui.navigation.Routes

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
 * 悬浮玻璃态胶囊底部导航栏（负责人：成员 A）。
 * 自动适配手势导航条安全区（navigationBarsPadding）并在大屏设备上约束最大宽度居中显示。
 *
 * @param currentRoute 当前所在一级 Tab 路由
 * @param isLightSurface 是否位于浅色背景页面（如实景广场），自动调整文字与边框对比度
 * @param pageCount 首页城市总数（仅在天气页 >1 时在胶囊上方显示精致分页小圆点）
 * @param currentPage 当前所在城市页索引
 * @param onSelectRoute 切换底部 Tab 回调
 */
@Composable
fun FloatingBottomDock(
    currentRoute: String,
    isLightSurface: Boolean,
    pageCount: Int = 0,
    currentPage: Int = 0,
    onSelectRoute: (String) -> Unit,
    modifier: Modifier = Modifier
) {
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

        val dockBg = if (isLightSurface) {
            Color.White.copy(alpha = 0.90f)
        } else {
            Color(0xFF1E293B).copy(alpha = 0.42f)
        }
        val dockBorder = if (isLightSurface) {
            Brush.verticalGradient(listOf(Color(0xFFE2E8F0), Color(0xFFCBD5E1)))
        } else {
            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.36f), Color.White.copy(alpha = 0.12f)))
        }

        Surface(
            modifier = Modifier.widthIn(max = 320.dp),
            shape = RoundedCornerShape(999.dp),
            color = dockBg,
            shadowElevation = if (isLightSurface) 10.dp else 0.dp,
            border = BorderStroke(0.9.dp, dockBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                dockTabs.forEach { tab ->
                    val selected = currentRoute == tab.route
                    val contentColor by animateColorAsState(
                        targetValue = when {
                            selected && isLightSurface -> Color(0xFF2563EB)
                            selected && !isLightSurface -> Color.White
                            !selected && isLightSurface -> Color(0xFF64748B)
                            else -> Color.White.copy(alpha = 0.65f)
                        },
                        label = "tab_color"
                    )
                    val pillBg by animateColorAsState(
                        targetValue = when {
                            selected && isLightSurface -> Color(0xFFEFF6FF)
                            selected && !isLightSurface -> Color.White.copy(alpha = 0.22f)
                            else -> Color.Transparent
                        },
                        label = "pill_bg"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(999.dp))
                            .background(pillBg)
                            .bouncyClickable(pressedScale = 0.92f) { onSelectRoute(tab.route) }
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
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
