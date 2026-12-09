package com.skywhisper.weather.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import com.skywhisper.weather.model.WeatherCondition
import com.skywhisper.weather.ui.theme.WeatherAtmosphere
import com.skywhisper.weather.ui.theme.atmosphereFor
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * 轻量粒子种子，避免在每帧重组时重新分配对象，确保 Android 11 (API 30) 满帧流畅。
 */
private data class ParticleSeed(
    val xRatio: Float,
    val yOffset: Float,
    val speed: Float,
    val size: Float,
    val alpha: Float
)

/**
 * 三层动态气象大气背景与滤镜组件（负责人：成员 A）。
 *
 * 1. 天空多段渐变底色层（支持跨城市滑动实时插值传入自定义 [atmosphere]）
 * 2. 气象专属氛围光晕/色温滤镜层
 * 3. Canvas 轻量粒子动画层（晴天光晕呼吸、云雾慢漂、雨丝斜落、雪花摆动、星点闪烁）
 *
 * @param condition 当前天气状态，用于选择粒子类型
 * @param modifier 修饰符
 * @param atmosphere 可选的已插值大气配色；为空时自动取 [condition] 对应配方
 * @param enableParticles 是否开启粒子动效（城市管理小卡片也可复用，设较低密度）
 * @param compactMode 卡片缩略模式（减少粒子数量节省 GPU 开销）
 */
@Composable
fun WeatherBackdrop(
    condition: WeatherCondition,
    modifier: Modifier = Modifier,
    atmosphere: WeatherAtmosphere = atmosphereFor(condition),
    enableParticles: Boolean = true,
    compactMode: Boolean = false
) {
    val infiniteTransition = rememberInfiniteTransition(label = "weather_backdrop")

    // 主循环时钟（0f..1f 线性循环，供雨雪与云层平滑位移）
    val cycle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (condition == WeatherCondition.RAINY || condition == WeatherCondition.THUNDERSTORM) 1800 else 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cycle"
    )

    // 呼吸脉冲时钟（供太阳光晕、星点闪烁、雷暴微光使用）
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val particleCount = if (compactMode) 14 else 38
    val seeds = remember(particleCount) {
        val rng = Random(20261209)
        List(particleCount) {
            ParticleSeed(
                xRatio = rng.nextFloat(),
                yOffset = rng.nextFloat(),
                speed = 0.65f + rng.nextFloat() * 0.9f,
                size = 0.5f + rng.nextFloat() * 1.1f,
                alpha = 0.25f + rng.nextFloat() * 0.55f
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(atmosphere.skyTop, atmosphere.skyMid, atmosphere.skyBottom)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // 第二层：气象专属光晕滤镜
            val glowCenter = when (condition) {
                WeatherCondition.SUNNY -> Offset(w * 0.84f, h * 0.14f)
                WeatherCondition.CLEAR_NIGHT -> Offset(w * 0.82f, h * 0.16f)
                else -> Offset(w * 0.5f, h * 0.18f)
            }
            val glowRadius = (w.coerceAtLeast(h) * (0.58f + pulse * 0.08f))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(atmosphere.filterGlow, Color.Transparent),
                    center = glowCenter,
                    radius = glowRadius
                ),
                radius = glowRadius,
                center = glowCenter
            )

            if (!enableParticles) return@Canvas

            // 第三层：Canvas 动态天气粒子
            when (condition) {
                WeatherCondition.SUNNY -> {
                    // 温暖太阳内环呼吸光晕
                    val sunCenter = Offset(w * 0.84f, h * 0.13f)
                    val baseR = w * (if (compactMode) 0.16f else 0.14f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0x99FFF7D6),
                                Color(0x33FFD166),
                                Color.Transparent
                            ),
                            center = sunCenter,
                            radius = baseR * (1.25f + pulse * 0.22f)
                        ),
                        radius = baseR * (1.25f + pulse * 0.22f),
                        center = sunCenter
                    )
                }

                WeatherCondition.CLOUDY, WeatherCondition.OVERCAST, WeatherCondition.FOGGY -> {
                    // 柔和流云/薄雾团水平缓漂
                    val cloudCount = if (compactMode) 3 else 5
                    val mistAlpha = when (condition) {
                        WeatherCondition.FOGGY -> 0.24f
                        WeatherCondition.OVERCAST -> 0.18f
                        else -> 0.22f
                    }
                    for (i in 0 until cloudCount) {
                        val s = seeds[i]
                        val driftX = ((s.xRatio + cycle * (0.25f + i * 0.06f)) % 1.4f - 0.2f) * w
                        val yPos = h * (0.12f + i * 0.09f)
                        val r = w * (0.34f + s.size * 0.16f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White.copy(alpha = mistAlpha), Color.Transparent),
                                center = Offset(driftX, yPos),
                                radius = r
                            ),
                            radius = r,
                            center = Offset(driftX, yPos)
                        )
                    }
                }

                WeatherCondition.RAINY, WeatherCondition.THUNDERSTORM -> {
                    // 带 12° 倾角的景深雨丝
                    seeds.forEach { s ->
                        val progress = (s.yOffset + cycle * s.speed) % 1f
                        val startY = progress * (h + 120f) - 60f
                        val startX = s.xRatio * w
                        val length = (if (compactMode) 18f else 34f) * s.size
                        drawLine(
                            color = Color.White.copy(alpha = s.alpha * 0.55f),
                            start = Offset(startX, startY),
                            end = Offset(startX - length * 0.22f, startY + length),
                            strokeWidth = (if (compactMode) 1.5f else 2.2f) * s.size,
                            cap = StrokeCap.Round
                        )
                    }
                    // 雷暴偶发微弱闪电脉冲
                    if (condition == WeatherCondition.THUNDERSTORM && pulse > 0.92f) {
                        drawRect(color = Color.White.copy(alpha = (pulse - 0.92f) * 1.4f))
                    }
                }

                WeatherCondition.SNOWY -> {
                    // 轻盈雪花带正弦水平摆动飘落
                    seeds.forEach { s ->
                        val progress = (s.yOffset + cycle * s.speed * 0.8f) % 1f
                        val y = progress * (h + 40f) - 20f
                        val sway = sin((progress * 2 * PI + s.xRatio * 6).toDouble()).toFloat() * 18f
                        val x = s.xRatio * w + sway
                        drawCircle(
                            color = Color.White.copy(alpha = s.alpha * 0.85f),
                            radius = (if (compactMode) 2.2f else 3.6f) * s.size,
                            center = Offset(x, y)
                        )
                    }
                }

                WeatherCondition.CLEAR_NIGHT -> {
                    // 繁星异步柔和闪烁
                    seeds.forEachIndexed { idx, s ->
                        val phase = (pulse + idx * 0.13f) % 1f
                        val starAlpha = (0.25f + 0.75f * sin(phase * PI).toFloat()) * s.alpha
                        drawCircle(
                            color = Color.White.copy(alpha = starAlpha.coerceIn(0.1f, 0.9f)),
                            radius = (if (compactMode) 1.4f else 2.1f) * s.size,
                            center = Offset(s.xRatio * w, s.yOffset * h * 0.65f)
                        )
                    }
                }
            }
        }
    }
}
