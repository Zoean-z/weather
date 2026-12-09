package com.skywhisper.weather.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import com.skywhisper.weather.model.WeatherCondition
import com.skywhisper.weather.ui.theme.WeatherAtmosphere
import com.skywhisper.weather.ui.theme.atmosphereFor
import kotlinx.coroutines.isActive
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
    val layer: Int,
    val phase: Float
)

/**
 * 三层动态气象大气背景与滤镜组件（负责人：成员 A）。
 *
 * 物理时钟升级：
 * - 采用 [withFrameNanos] 单调递增连续秒表驱动全部雨、雪、云、星、光晕动画，
 *   彻底消除固定周期重置导致的粒子“瞬移/鬼畜”接缝，自动适配 60Hz/90Hz/120Hz 屏幕
 * - [enableParticles] 为 false 时完全跳过帧循环，零 GPU 额外开销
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
            // 静态高性能大气光晕与雨云层次（用于城市管理卡片与转场瞬间）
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
    // 单调递增连续物理时间（秒），永不归零重置，杜绝任何循环接缝跳变
    var elapsedSec by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var lastFrameNanos = 0L
        while (isActive) {
            withFrameNanos { frameNanos ->
                if (lastFrameNanos != 0L) {
                    // 单帧步长上限 0.05s，切后台再返回也不会跳帧
                    val dt = ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceAtMost(0.05f)
                    elapsedSec += dt
                }
                lastFrameNanos = frameNanos
            }
        }
    }

    val particleCount = when {
        compactMode -> 16
        condition == WeatherCondition.RAINY || condition == WeatherCondition.THUNDERSTORM -> 64
        else -> 40
    }

    val seeds = remember(particleCount) {
        val rng = Random(20261209)
        List(particleCount) { idx ->
            val layer = when {
                idx % 5 == 0 -> 2 // 20% 近景
                idx % 2 == 0 -> 1 // 40% 中景
                else -> 0         // 40% 远景
            }
            ParticleSeed(
                xRatio = rng.nextFloat(),
                yOffset = rng.nextFloat(),
                speed = when (layer) {
                    2 -> 0.95f + rng.nextFloat() * 0.35f  // 约 1.0~1.3 屏/秒
                    1 -> 0.65f + rng.nextFloat() * 0.25f  // 约 0.65~0.9 屏/秒
                    else -> 0.40f + rng.nextFloat() * 0.18f // 约 0.4~0.58 屏/秒
                },
                size = 0.70f + rng.nextFloat() * 0.75f,
                alpha = when (layer) {
                    2 -> 0.34f + rng.nextFloat() * 0.18f
                    1 -> 0.20f + rng.nextFloat() * 0.14f
                    else -> 0.09f + rng.nextFloat() * 0.09f
                },
                layer = layer,
                phase = rng.nextFloat() * (2f * PI.toFloat())
            )
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val t = elapsedSec
        val breathe = 0.5f + 0.5f * sin(t * 0.9f)

        // 柔和呼吸氛围光晕
        val glowCenter = when (condition) {
            WeatherCondition.SUNNY -> Offset(w * 0.84f, h * 0.14f)
            WeatherCondition.CLEAR_NIGHT -> Offset(w * 0.82f, h * 0.16f)
            else -> Offset(w * 0.5f, h * 0.18f)
        }
        val glowRadius = w.coerceAtLeast(h) * (0.58f + breathe * 0.07f)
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
                        radius = baseR * (1.25f + breathe * 0.22f)
                    ),
                    radius = baseR * (1.25f + breathe * 0.22f),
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
                    // 极缓匀速漂移：每朵云跨屏约需 45~65 秒，移出屏幕右侧后平滑从左侧重入
                    val cloudSpeed = 0.016f + i * 0.0035f
                    val driftRatio = ((s.xRatio * 1.8f + t * cloudSpeed) % 1.8f) - 0.4f
                    val driftX = driftRatio * w
                    val yPos = h * (0.11f + i * 0.085f) + sin(t * 0.25f + s.phase) * 8f
                    val r = w * (0.34f + s.size * 0.15f)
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

                val windTilt = 0.13f
                seeds.forEach { s ->
                    val length = when (s.layer) {
                        2 -> (if (compactMode) 32f else 74f) * s.size
                        1 -> (if (compactMode) 22f else 50f) * s.size
                        else -> (if (compactMode) 15f else 30f) * s.size
                    }
                    val strokeW = when (s.layer) {
                        2 -> if (compactMode) 1.3f else 1.8f
                        1 -> if (compactMode) 0.95f else 1.25f
                        else -> if (compactMode) 0.65f else 0.85f
                    }

                    // 连续无接缝下落（移出底部后再从顶部屏外平滑进入）
                    val travelH = h + length * 2.4f
                    val progress = (s.yOffset + t * s.speed) % 1f
                    val headY = progress * travelH - length * 0.4f
                    val horizontalSpan = w + h * windTilt + 60f
                    val headX = ((s.xRatio * horizontalSpan - progress * h * windTilt) % horizontalSpan + horizontalSpan) % horizontalSpan - 30f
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
                            color = Color.White.copy(alpha = s.alpha * 0.72f),
                            radius = strokeW * 0.85f,
                            center = end
                        )
                    }
                }

                // 雷暴低频偶发微闪（约每 7 秒柔和一闪）
                if (condition == WeatherCondition.THUNDERSTORM) {
                    val flashCycle = t % 7.5f
                    if (flashCycle < 0.18f) {
                        val intensity = sin((flashCycle / 0.18f) * PI).toFloat() * 0.22f
                        drawRect(color = Color.White.copy(alpha = intensity))
                    }
                }
            }

            WeatherCondition.SNOWY -> {
                seeds.forEach { s ->
                    // 轻柔慢速雪花：约 8~14 秒飘完一屏，配合连续正弦左右轻摆
                    val snowSpeed = s.speed * 0.11f
                    val progress = (s.yOffset + t * snowSpeed) % 1f
                    val y = progress * (h + 50f) - 25f
                    val sway = sin(t * (0.9f + s.layer * 0.35f) + s.phase) * (14f + s.layer * 6f)
                    val x = s.xRatio * w + sway
                    drawCircle(
                        color = Color.White.copy(alpha = (s.alpha * 1.45f).coerceAtMost(0.86f)),
                        radius = (if (compactMode) 2.0f else 3.3f) * s.size,
                        center = Offset(x, y)
                    )
                }
            }

            WeatherCondition.CLEAR_NIGHT -> {
                seeds.forEach { s ->
                    val twinkle = 0.5f + 0.5f * sin(t * (1.2f + s.layer * 0.45f) + s.phase)
                    val starAlpha = (0.22f + 0.78f * twinkle) * (s.alpha * 1.55f)
                    drawCircle(
                        color = Color.White.copy(alpha = starAlpha.coerceIn(0.12f, 0.92f)),
                        radius = (if (compactMode) 1.4f else 2.1f) * s.size,
                        center = Offset(s.xRatio * w, s.yOffset * h * 0.65f)
                    )
                }
            }
        }
    }
}
