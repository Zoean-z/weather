package com.skywhisper.weather.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.DeviceThermostat
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skywhisper.weather.model.DailyForecast
import com.skywhisper.weather.model.WeatherNow
import com.skywhisper.weather.ui.settings.displayTemp
import com.skywhisper.weather.ui.settings.tempUnitSymbol
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 下滑多维气象 Bento 2列响应式指标网格（负责人：成员 A）。
 * 包含：体感温度光谱卡、风向风力罗盘卡、湿度与气压卡、日出日落金色弧线卡、AQI 仪表盘、紫外线与能见度卡。
 * 所有子卡片采用均分权重 + 弹性最小高度，确保小屏与宽屏均不挤压重叠。
 */
@Composable
fun BentoMetricGrid(
    now: WeatherNow,
    today: DailyForecast?,
    useFahrenheit: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 第 1 行：体感温度 + 风向罗盘
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FeelsLikeCard(
                feelsLike = now.feelsLike,
                useFahrenheit = useFahrenheit,
                modifier = Modifier.weight(1f)
            )
            WindCompassCard(
                windDir = now.windDir,
                windScale = now.windScale,
                modifier = Modifier.weight(1f)
            )
        }

        // 第 2 行：湿度气压 + 日出日落弧线
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HumidityCard(
                humidity = now.humidity,
                pressure = now.pressure,
                modifier = Modifier.weight(1f)
            )
            SunArcCard(
                sunrise = today?.sunrise ?: "07:24",
                sunset = today?.sunset ?: "16:52",
                modifier = Modifier.weight(1f)
            )
        }

        // 第 3 行：空气质量 AQI + 紫外线/能见度
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AqiGaugeCard(
                aqi = now.aqi ?: 38,
                category = now.aqiCategory ?: "优",
                modifier = Modifier.weight(1f)
            )
            UvVisibilityCard(
                uvIndex = today?.uvIndex ?: 3,
                visKm = now.vis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MetricHeader(title: String, icon: ImageVector) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = Color.White.copy(alpha = 0.78f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.size(18.dp)
        )
    }
}

/** 体感温度光谱卡 */
@Composable
private fun FeelsLikeCard(
    feelsLike: Int,
    useFahrenheit: Boolean,
    modifier: Modifier = Modifier
) {
    val fraction by animateFloatAsState(
        targetValue = ((feelsLike + 15f) / 55f).coerceIn(0.05f, 0.95f),
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy),
        label = "feels_like"
    )
    val comfortLabel = when {
        feelsLike <= 0 -> "寒冷"
        feelsLike <= 10 -> "偏冷"
        feelsLike <= 24 -> "舒适"
        feelsLike <= 30 -> "偏热"
        else -> "炎热"
    }

    GlassCard(
        modifier = modifier.heightIn(min = 146.dp),
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        MetricHeader("体感温度", Icons.Rounded.DeviceThermostat)
        Spacer(modifier = Modifier.height(22.dp))

        // 蓝 -> 青 -> 黄 -> 红 温度光谱条
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
        ) {
            val barH = 6.dp.toPx()
            val cy = size.height / 2f
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    listOf(
                        Color(0xFF38BDF8),
                        Color(0xFF4ADE80),
                        Color(0xFFFACC15),
                        Color(0xFFFB7185)
                    )
                ),
                topLeft = Offset(0f, cy - barH / 2f),
                size = Size(size.width, barH),
                cornerRadius = CornerRadius(barH / 2f, barH / 2f)
            )
            val dotX = size.width * fraction
            drawCircle(color = Color.White, radius = 6.dp.toPx(), center = Offset(dotX, cy))
        }

        Spacer(modifier = Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = "${displayTemp(feelsLike, useFahrenheit)}${tempUnitSymbol(useFahrenheit)}",
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
            Text(
                text = comfortLabel,
                color = Color.White.copy(alpha = 0.80f),
                fontSize = 13.sp,
                maxLines = 1
            )
        }
    }
}

/** 风向风力罗盘卡（带弹性旋转指针） */
@Composable
private fun WindCompassCard(
    windDir: String,
    windScale: String,
    modifier: Modifier = Modifier
) {
    val targetAngle = when {
        windDir.contains("东北") -> 45f
        windDir.contains("东南") -> 135f
        windDir.contains("西南") -> 225f
        windDir.contains("西北") -> 315f
        windDir.contains("北") -> 0f
        windDir.contains("东") -> 90f
        windDir.contains("南") -> 180f
        windDir.contains("西") -> 270f
        else -> 315f
    }
    val animatedAngle by animateFloatAsState(
        targetValue = targetAngle,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "wind_angle"
    )

    GlassCard(
        modifier = modifier.heightIn(min = 146.dp),
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        MetricHeader(windDir.ifBlank { "风向" }, Icons.Rounded.Air)
        Spacer(modifier = Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(94.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(86.dp)) {
                val r = size.minDimension / 2f
                val center = Offset(size.width / 2f, size.height / 2f)

                // 36 个罗盘精细刻度
                for (i in 0 until 36) {
                    val rad = (i * 10.0) * PI / 180.0
                    val isCardinal = i % 9 == 0
                    val inner = r - (if (isCardinal) 7.dp.toPx() else 4.dp.toPx())
                    drawLine(
                        color = Color.White.copy(alpha = if (isCardinal) 0.72f else 0.28f),
                        start = Offset(
                            center.x + (inner * cos(rad)).toFloat(),
                            center.y + (inner * sin(rad)).toFloat()
                        ),
                        end = Offset(
                            center.x + (r * cos(rad)).toFloat(),
                            center.y + (r * sin(rad)).toFloat()
                        ),
                        strokeWidth = if (isCardinal) 1.6.dp.toPx() else 1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // 风向指针
                val rad = (animatedAngle - 90f) * PI / 180.0
                val tip = Offset(
                    center.x + ((r - 6.dp.toPx()) * cos(rad)).toFloat(),
                    center.y + ((r - 6.dp.toPx()) * sin(rad)).toFloat()
                )
                val tail = Offset(
                    center.x - ((r - 12.dp.toPx()) * cos(rad)).toFloat(),
                    center.y - ((r - 12.dp.toPx()) * sin(rad)).toFloat()
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.85f),
                    start = tail,
                    end = tip,
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(color = Color(0xFF38BDF8), radius = 4.dp.toPx(), center = tip)

                // 中心圆徽章背景
                drawCircle(
                    color = Color.White.copy(alpha = 0.22f),
                    radius = 22.dp.toPx(),
                    center = center
                )
            }

            // 中心风力文字
            Text(
                text = "${windScale}级",
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

/** 湿度与气压卡 */
@Composable
private fun HumidityCard(
    humidity: Int,
    pressure: Int,
    modifier: Modifier = Modifier
) {
    val label = when {
        humidity < 35 -> "干燥"
        humidity <= 65 -> "舒适"
        else -> "潮湿"
    }
    GlassCard(
        modifier = modifier.heightIn(min = 146.dp),
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        MetricHeader("湿度", Icons.Rounded.WaterDrop)
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "${humidity}%",
            color = Color.White,
            fontSize = 30.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 13.sp
            )
            Text(
                text = "${pressure}hPa",
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 11.sp,
                maxLines = 1
            )
        }
    }
}

/** 日出日落金色弧线轨迹卡 */
@Composable
private fun SunArcCard(
    sunrise: String,
    sunset: String,
    modifier: Modifier = Modifier
) {
    // 计算白天太阳弧线进度（默认演示落在黄金 0.62 位置，清晰展示发光太阳与剩余虚线）
    val sunProgress by animateFloatAsState(
        targetValue = 0.62f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy),
        label = "sun_progress"
    )

    GlassCard(
        modifier = modifier.heightIn(min = 146.dp),
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        MetricHeader("日出日落", Icons.Rounded.WbTwilight)
        Spacer(modifier = Modifier.height(10.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
        ) {
            val arcW = size.width * 0.86f
            val arcH = size.height * 1.45f
            val left = (size.width - arcW) / 2f
            val top = 8.dp.toPx()

            // 全程半圆虚线轨迹
            drawArc(
                color = Color.White.copy(alpha = 0.30f),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(left, top),
                size = Size(arcW, arcH),
                style = Stroke(
                    width = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                )
            )

            // 已走过的金色实线弧
            val sweep = 180f * sunProgress
            drawArc(
                brush = Brush.horizontalGradient(listOf(Color(0xFFFDE047), Color(0xFFFB923C))),
                startAngle = 180f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(left, top),
                size = Size(arcW, arcH),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            // 太阳发光圆点
            val rad = (180.0 + sweep) * PI / 180.0
            val cx = left + arcW / 2f + (arcW / 2f * cos(rad)).toFloat()
            val cy = top + arcH / 2f + (arcH / 2f * sin(rad)).toFloat()
            drawCircle(color = Color(0x55FDE047), radius = 11.dp.toPx(), center = Offset(cx, cy))
            drawCircle(color = Color(0xFFFFE066), radius = 5.5.dp.toPx(), center = Offset(cx, cy))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = sunrise, color = Color.White.copy(alpha = 0.80f), fontSize = 11.sp)
            Text(text = sunset, color = Color.White.copy(alpha = 0.80f), fontSize = 11.sp)
        }
    }
}

/** 空气质量 AQI 240° 仪表盘卡 */
@Composable
private fun AqiGaugeCard(
    aqi: Int,
    category: String,
    modifier: Modifier = Modifier
) {
    val progress by animateFloatAsState(
        targetValue = (aqi / 200f).coerceIn(0.08f, 1f),
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy),
        label = "aqi_progress"
    )
    val gaugeColor = when {
        aqi <= 50 -> Color(0xFF4ADE80)
        aqi <= 100 -> Color(0xFFFACC15)
        aqi <= 150 -> Color(0xFFFB923C)
        else -> Color(0xFFF87171)
    }

    GlassCard(
        modifier = modifier.heightIn(min = 146.dp),
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        MetricHeader("空气质量", Icons.Rounded.Eco)
        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(84.dp)) {
                val stroke = 6.dp.toPx()
                drawArc(
                    color = Color.White.copy(alpha = 0.18f),
                    startAngle = 150f,
                    sweepAngle = 240f,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                drawArc(
                    color = gaugeColor,
                    startAngle = 150f,
                    sweepAngle = 240f * progress,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "$aqi",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = category,
                    color = gaugeColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

/** 紫外线与能见度卡 */
@Composable
private fun UvVisibilityCard(
    uvIndex: Int,
    visKm: Int,
    modifier: Modifier = Modifier
) {
    val uvLabel = when {
        uvIndex <= 2 -> "最弱"
        uvIndex <= 4 -> "弱"
        uvIndex <= 6 -> "中等"
        uvIndex <= 9 -> "强"
        else -> "很强"
    }
    val uvFraction = (uvIndex / 11f).coerceIn(0.06f, 0.96f)

    GlassCard(
        modifier = modifier.heightIn(min = 146.dp),
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        MetricHeader("紫外线 · 能见度", Icons.Rounded.WbSunny)
        Spacer(modifier = Modifier.height(18.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
        ) {
            val barH = 6.dp.toPx()
            val cy = size.height / 2f
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    listOf(Color(0xFF4ADE80), Color(0xFFFACC15), Color(0xFFFB923C), Color(0xFFC084FC))
                ),
                topLeft = Offset(0f, cy - barH / 2f),
                size = Size(size.width, barH),
                cornerRadius = CornerRadius(barH / 2f, barH / 2f)
            )
            drawCircle(
                color = Color.White,
                radius = 5.5.dp.toPx(),
                center = Offset(size.width * uvFraction, cy)
            )
        }

        Spacer(modifier = Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "${uvIndex}级",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = uvLabel,
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 12.sp
                )
            }
            Text(
                text = "${visKm}km",
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 11.sp
            )
        }
    }
}
