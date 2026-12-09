package com.skywhisper.weather.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skywhisper.weather.model.DailyForecast
import com.skywhisper.weather.ui.settings.displayTemp
import com.skywhisper.weather.ui.theme.weatherIconFor
import com.skywhisper.weather.ui.theme.weatherIconTint

/**
 * 未来 7 天天气预报玻璃态卡片（负责人：成员 A）。
 * 在紧凑屏与宽屏下均通过弹性权重排版，展示日期、星期、图标、湿度与全周归一化高低温区间条。
 */
@Composable
fun DailyForecastCard(
    daily: List<DailyForecast>,
    useFahrenheit: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (daily.isEmpty()) return

    val weekMin = remember(daily) { daily.minOf { it.tempMin } }
    val weekMax = remember(daily) { daily.maxOf { it.tempMax } }
    val weekSpan = (weekMax - weekMin).coerceAtLeast(1)

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text(
            text = "未来7天预报",
            color = Color.White.copy(alpha = 0.85f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(10.dp))

        daily.forEachIndexed { index, item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 日期 + 星期
                Column(modifier = Modifier.width(56.dp)) {
                    Text(
                        text = item.dayLabel,
                        color = if (index == 0) Color.White else Color.White.copy(alpha = 0.90f),
                        fontSize = 14.sp,
                        fontWeight = if (index == 0) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.fxDate.takeLast(5),
                        color = Color.White.copy(alpha = 0.56f),
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }

                // 图标 + 湿度/天气文字
                Row(
                    modifier = Modifier.width(74.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Start
                ) {
                    Icon(
                        imageVector = weatherIconFor(item.conditionDay),
                        contentDescription = item.textDay,
                        tint = weatherIconTint(item.conditionDay),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = item.textDay,
                        color = Color.White.copy(alpha = 0.82f),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // 最低温
                Text(
                    text = "${displayTemp(item.tempMin, useFahrenheit)}°",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 13.sp,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(34.dp)
                )

                // 全周归一化温度条（自动填充剩余空间，完美适配各类屏幕宽度）
                val startFraction = (item.tempMin - weekMin).toFloat() / weekSpan.toFloat()
                val endFraction = (item.tempMax - weekMin).toFloat() / weekSpan.toFloat()
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .padding(horizontal = 8.dp)
                ) {
                    val r = CornerRadius(size.height / 2f, size.height / 2f)
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.16f),
                        cornerRadius = r
                    )
                    val barStart = size.width * startFraction
                    val barWidth = (size.width * (endFraction - startFraction)).coerceAtLeast(size.height)
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color(0xFF38BDF8), Color(0xFF4ADE80), Color(0xFFFBBF24))
                        ),
                        topLeft = Offset(barStart, 0f),
                        size = Size(barWidth, size.height),
                        cornerRadius = r
                    )
                }

                // 最高温
                Text(
                    text = "${displayTemp(item.tempMax, useFahrenheit)}°",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(34.dp)
                )
            }

            if (index != daily.lastIndex) {
                HorizontalDivider(
                    color = Color.White.copy(alpha = 0.10f),
                    thickness = 0.6.dp
                )
            }
        }
    }
}
