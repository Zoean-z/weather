package com.skywhisper.weather.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skywhisper.weather.model.HourlyForecast
import com.skywhisper.weather.ui.settings.displayTemp
import com.skywhisper.weather.ui.theme.weatherIconFor
import com.skywhisper.weather.ui.theme.weatherIconTint

/**
 * 可横向滑动的 24 小时温度与湿度趋势曲线组件（负责人：成员 A）。
 *
 * 视觉特点（对齐参考图与 08 规范）：
 * - 外层支持顺滑横向滑动浏览每小时详情
 * - Canvas 绘制平滑三次贝塞尔温度曲线，使用冷青到嫩绿再到暖黄的渐变描边
 * - 点击任意小时列可切换高亮聚光带、白色发光圆环与垂直虚线
 * - 底部对齐天气图标、时间标签与湿度/降水概率
 *
 * @param hourly 逐小时预报列表
 * @param sunsetTime 可选日落时间字符串（如 "16:52"），用于高亮日落节点
 * @param modifier 修饰符
 */
@Composable
fun HourlyTrendChart(
    hourly: List<HourlyForecast>,
    sunsetTime: String? = null,
    useFahrenheit: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (hourly.isEmpty()) return

    var selectedIndex by remember(hourly) { mutableIntStateOf(0) }
    val scrollState = rememberScrollState()
    val itemWidth = 68.dp
    val totalWidth = itemWidth * hourly.size

    val minTemp = remember(hourly) { hourly.minOf { it.temp } }
    val maxTemp = remember(hourly) { hourly.maxOf { it.temp } }
    val tempSpan = (maxTemp - minTemp).coerceAtLeast(1)

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "24小时趋势",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            val current = hourly.getOrNull(selectedIndex)
            if (current != null) {
                Text(
                    text = "${current.hourLabel} · ${current.text} ${displayTemp(current.temp, useFahrenheit)}° · 湿度${current.humidity}%",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 12.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState)
        ) {
            Box(
                modifier = Modifier
                    .width(totalWidth)
                    .height(186.dp)
            ) {
                // 1. 选中列的纵向柔和聚光带
                Row(modifier = Modifier.matchParentSize()) {
                    hourly.forEachIndexed { index, _ ->
                        Box(
                            modifier = Modifier
                                .width(itemWidth)
                                .fillMaxHeight()
                                .background(
                                    if (index == selectedIndex) {
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.White.copy(alpha = 0.16f),
                                                Color.White.copy(alpha = 0.04f),
                                                Color.Transparent
                                            )
                                        )
                                    } else {
                                        Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                                    }
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { selectedIndex = index }
                        )
                    }
                }

                // 2. Canvas 贝塞尔曲线 + 基准虚线 + 选中节点圆环
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .padding(top = 24.dp)
                ) {
                    val colW = size.width / hourly.size
                    val topPad = 14.dp.toPx()
                    val bottomPad = 16.dp.toPx()
                    val chartH = (size.height - topPad - bottomPad).coerceAtLeast(10f)

                    val points = hourly.mapIndexed { idx, item ->
                        val x = colW * idx + colW / 2f
                        val normalized = (item.temp - minTemp).toFloat() / tempSpan.toFloat()
                        val y = topPad + chartH * (1f - normalized)
                        Offset(x, y)
                    }

                    // 参考水平虚线（对齐选中节点高度）
                    val activePt = points[selectedIndex.coerceIn(points.indices)]
                    drawLine(
                        color = Color.White.copy(alpha = 0.25f),
                        start = Offset(0f, activePt.y),
                        end = Offset(size.width, activePt.y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    )

                    // 选中节点向下的垂直虚线
                    drawLine(
                        color = Color.White.copy(alpha = 0.55f),
                        start = Offset(activePt.x, activePt.y + 8.dp.toPx()),
                        end = Offset(activePt.x, size.height),
                        strokeWidth = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    )

                    // 构造三次贝塞尔平滑路径 + 下方柔和渐变填充
                    val curvePath = Path()
                    val fillPath = Path()
                    points.forEachIndexed { idx, pt ->
                        if (idx == 0) {
                            curvePath.moveTo(pt.x, pt.y)
                            fillPath.moveTo(pt.x, size.height)
                            fillPath.lineTo(pt.x, pt.y)
                        } else {
                            val prev = points[idx - 1]
                            val cx = (prev.x + pt.x) / 2f
                            curvePath.cubicTo(cx, prev.y, cx, pt.y, pt.x, pt.y)
                            fillPath.cubicTo(cx, prev.y, cx, pt.y, pt.x, pt.y)
                        }
                    }
                    fillPath.lineTo(points.last().x, size.height)
                    fillPath.close()

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF67E8F9).copy(alpha = 0.22f),
                                Color.Transparent
                            ),
                            startY = topPad,
                            endY = size.height
                        )
                    )

                    drawPath(
                        path = curvePath,
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF38BDF8),
                                Color(0xFF4ADE80),
                                Color(0xFFFACC15)
                            )
                        ),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // 绘制节点圆点（最高温点与选中点高亮）
                    val peakIdx = hourly.indices.maxByOrNull { hourly[it].temp } ?: -1
                    points.forEachIndexed { idx, pt ->
                        if (idx == selectedIndex) {
                            drawCircle(
                                color = Color(0xFF38BDF8).copy(alpha = 0.35f),
                                radius = 11.dp.toPx(),
                                center = pt
                            )
                            drawCircle(
                                color = Color.White,
                                radius = 6.5.dp.toPx(),
                                center = pt
                            )
                            drawCircle(
                                color = Color(0xFF0284C7),
                                radius = 6.5.dp.toPx(),
                                center = pt,
                                style = Stroke(width = 2.dp.toPx())
                            )
                        } else if (idx == peakIdx) {
                            drawCircle(
                                color = Color(0xFF4ADE80),
                                radius = 4.dp.toPx(),
                                center = pt
                            )
                        }
                    }
                }

                // 3. 顶部温度数字 + 底部天气图标、时间与降水/湿度标注
                Row(modifier = Modifier.matchParentSize()) {
                    hourly.forEachIndexed { index, item ->
                        val isSelected = index == selectedIndex
                        val isSunset = item.text == "日落"
                        Column(
                            modifier = Modifier
                                .width(itemWidth)
                                .fillMaxHeight()
                                .padding(top = 4.dp, bottom = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${displayTemp(item.temp, useFahrenheit)}°",
                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.80f),
                                fontSize = if (isSelected) 15.sp else 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )

                            Spacer(modifier = Modifier.height(74.dp))

                            Icon(
                                imageVector = if (isSunset) Icons.Rounded.WbTwilight else weatherIconFor(item.condition),
                                contentDescription = item.text,
                                tint = if (isSunset) Color(0xFFFDE047) else weatherIconTint(item.condition),
                                modifier = Modifier.size(22.dp)
                            )

                            Text(
                                text = if (isSunset && !sunsetTime.isNullOrBlank()) sunsetTime else item.hourLabel,
                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.72f),
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            )

                            Text(
                                text = if (item.pop >= 30) "${item.pop}%雨" else "${item.humidity}%",
                                color = if (item.pop >= 30) Color(0xFF7DD3FC) else Color.White.copy(alpha = 0.56f),
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
