package com.skywhisper.weather.ui.components

import androidx.compose.animation.animateColorAsState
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
 * 轻量粒子种子，带景深层级（0=远景、1=中景、2=近景）。
 */
private data class ParticleSeed(
    val xRatio: Float,
    val yOffset: Float,
    val speed: Float,
    val size: Float,
    val alpha: Float,
    val layer: Int
)

/**
 * 三层动态气象大气背景与滤镜组件（负责人：成员 A）。
 *
 * 优化亮点：
 * - [enableParticles] 为 false 时完全跳过无限动画注册，城市管理多卡片场景零 GPU 竞争
 * - [animatePalette] 为 true 时自动对天空色做 420ms 平滑过渡，用于底层常驻天空画布
 * - 雨天采用远/中/近三层景深 + 透明到微亮渐变拖尾雨丝 + 顶部雨云压暗与底部水汽薄雾
 */
@Composable
fun WeatherBackdrop(
    condition: WeatherCondition,
    modifier: Modifier = Modifier,
    atmosphere: WeatherAtmosphere = atmosphereFor(condition),
    enableParticles: Boolean = true,
    compactMode: Boolean = false,
    animatePalette: Boolean = false
) {
    val skyTop by animateColorAsState(
        targetValue = atmosphere.skyTop,
        animationSpec = tween(if (animatePalette) 420 else 0),
        label = "sky_top"
    )
    val skyMid by animateColorAsState(
        targetValue = atmosphere.skyMid,
        animationSpec = tween(if (animatePalette) 420 else 0),
        label = "sky_mid"
    )
    val skyBottom by animateColorAsState(
        targetValue = atmosphere.skyBottom,
        animationSpec = tween(if (animatePalette) 420 else 0),
        label = "sky_bottom"
    )
    val filterGlow by animateColorAsState(
        targetValue = atmosphere.filterGlow,
        animationSpec = tween(if (animatePalette) 420 else 0),
        label = "filter_glow"
    )

    val effectiveTop = if (animatePalette) skyTop else atmosphere.skyTop
    val effectiveMid = if (animatePalette) skyMid else atmosphere.skyMid
    val effectiveBottom = if (animatePalette) skyBottom else atmosphere.skyBottom
    val effectiveGlow = if (animatePalette) filterGlow else atmosphere.filterGlow

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(effectiveTop, effectiveMid, effectiveBottom)
                )
            )
    ) {
        if (!enableParticles) {
            // 静态高性能大气光晕与雨云层次（用于城市管理卡片与转场瞬间，零动画帧开销）
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val glowCenter = when (condition) {
                    WeatherCondition.SUNNY -> Offset(w * 0.84f, h * 0.22f)
                    WeatherCondition.CLEAR_NIGHT -> Offset(w * 0.82f, h * 0.24f)
                    else -> Offset(w * 0.52f, h * 0.24f)
                }
                val glowRadius = w.coerceAtLeast(h) * 0.62f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(effectiveGlow, Color.Transparent),
                        center = glowCenter,
                        radius = glowRadius
                    ),
                    radius = glowRadius,
                    center = glowCenter
                )
                if (condition == WeatherCondition.RAINY || condition == WeatherCondition.THUNDERSTORM) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0x2E111827), Color.Transparent, Color(0x1ACBE2F6))
                        )
                    )
                }
            }
        } else {
            LiveParticleCanvas(
                condition = condition,
                filterGlow = effectiveGlow,
                compactMode = compactMode
            )
        }
    }
}

@Composable
private fun LiveParticleCanvas(
    condition: WeatherCondition,
    filterGlow: Color,
    compactMode: Boolean
) {
    val infiniteTransition = rememberInfiniteTransition(label = "weather_backdrop")

    val cycleDuration = when (condition) {
        WeatherCondition.RAINY, WeatherCondition.THUNDERSTORM -> 1400
        WeatherCondition.SNOWY -> 9500
        else -> 13000
    }
    val cycle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = cycleDuration, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cycle"
    )

    val pulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val particleCount = when {
        compactMode -> 16
        condition == WeatherCondition.RAINY || condition == WeatherCondition.THUNDERSTORM -> 68
        else -> 40
    }

    val seeds = remember(particleCount) {
        val rng = Random(20261209)
        List(particleCount) { idx ->
            val layer = when {
                idx % 5 == 0 -> 2
                idx % 2 == 0 -> 1
                else -> 0
            }
            ParticleSeed(
                xRatio = rng.nextFloat(),
                yOffset = rng.nextFloat(),
                speed = when (layer) {
                    2 -> 1.25f + rng.nextFloat() * 0.45f
                    1 -> 0.85f + rng.nextFloat() * 0.35f
                    else -> 0.50f + rng.nextFloat() * 0.25f
                },
                size = 0.65f + rng.nextFloat() * 0.85f,
                alpha = when (layer) {
                    2 -> 0.34f + rng.nextFloat() * 0.20f
                    1 -> 0.20f + rng.nextFloat() * 0.16f
                    else -> 0.09f + rng.nextFloat() * 0.10f
                },
                layer = layer
            )
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        val glowCenter = when (condition) {
            WeatherCondition.SUNNY -> Offset(w * 0.84f, h * 0.14f)
            WeatherCondition.CLEAR_NIGHT -> Offset(w * 0.82f, h * 0.16f)
            else -> Offset(w * 0.5f, h * 0.18f)
        }
        val glowRadius = w.coerceAtLeast(h) * (0.58f + pulse * 0.08f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(filterGlow, Color.Transparent),
                center = glowCenter,
                radius = glowRadius
            ),
            radius = glowRadius,
            center = glowCenter
        )

        when (condition) {
            WeatherCondition.SUNNY -> {
                val sunCenter = Offset(w * 0.84f, h * 0.13f)
                val baseR = w * (if (compactMode) 0.16f else 0.14f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x99FFF7D6), Color(0x33FFD166), Color.Transparent),
                        center = sunCenter,
                        radius = baseR * (1.25f + pulse * 0.22f)
                    ),
                    radius = baseR * (1.25f + pulse * 0.22f),
                    center = sunCenter
                )
            }

            WeatherCondition.CLOUDY, WeatherCondition.OVERCAST, WeatherCondition.FOGGY -> {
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
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0x33111827),
                            Color.Transparent,
                            Color.Transparent,
                            Color(0x22CBE2F6)
                        )
                    )
                )

                val windTilt = 0.14f
                seeds.forEach { s ->
                    val progress = (s.yOffset + cycle * s.speed) % 1f
                    val length = when (s.layer) {
                        2 -> (if (compactMode) 34f else 78f) * s.size
                        1 -> (if (compactMode) 24f else 52f) * s.size
                        else -> (if (compactMode) 16f else 32f) * s.size
                    }
                    val strokeW = when (s.layer) {
                        2 -> if (compactMode) 1.3f else 1.8f
                        1 -> if (compactMode) 0.95f else 1.25f
                        else -> if (compactMode) 0.65f else 0.85f
                    }

                    val headY = progress * (h + length * 2f) - length * 0.5f
                    val headX = (s.xRatio * (w + 100f)) - progress * h * windTilt
                    val tailX = headX + length * windTilt
                    val tailY = headY - length

                    val start = Offset(tailX, tailY)
                    val end = Offset(headX, headY)

                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0xFFE0F2FE).copy(alpha = s.alpha * 0.55f),
                                Color.White.copy(alpha = s.alpha)
                            ),
                            start = start,
                            end = end
                        ),
                        start = start,
                        end = end,
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )

                    if (!compactMode && s.layer == 2) {
                        drawCircle(
                            color = Color.White.copy(alpha = s.alpha * 0.75f),
                            radius = strokeW * 0.85f,
                            center = end
                        )
                    }
                }

                if (condition == WeatherCondition.THUNDERSTORM && pulse > 0.93f) {
                    drawRect(color = Color.White.copy(alpha = (pulse - 0.93f) * 1.3f))
                }
            }

            WeatherCondition.SNOWY -> {
                seeds.forEach { s ->
                    val progress = (s.yOffset + cycle * s.speed * 0.8f) % 1f
                    val y = progress * (h + 40f) - 20f
                    val sway = sin((progress * 2 * PI + s.xRatio * 6).toDouble()).toFloat() * 18f
                    val x = s.xRatio * w + sway
                    drawCircle(
                        color = Color.White.copy(alpha = (s.alpha * 1.4f).coerceAtMost(0.85f)),
                        radius = (if (compactMode) 2.0f else 3.4f) * s.size,
                        center = Offset(x, y)
                    )
                }
            }

            WeatherCondition.CLEAR_NIGHT -> {
                seeds.forEachIndexed { idx, s ->
                    val phase = (pulse + idx * 0.13f) % 1f
                    val starAlpha = (0.25f + 0.75f * sin(phase * PI).toFloat()) * (s.alpha * 1.5f)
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
