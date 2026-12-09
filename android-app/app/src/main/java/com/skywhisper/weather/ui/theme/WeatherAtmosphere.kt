package com.skywhisper.weather.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.FilterDrama
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import com.skywhisper.weather.model.WeatherCondition

/**
 * 气象动态滤镜色彩模型（负责人：成员 A）。
 * 用于描述不同天气下的三段天空渐变、氛围光晕滤镜与装饰粒子色彩，
 * 支持在多城市横向滑动时进行连续线性插值（lerp）。
 */
data class WeatherAtmosphere(
    val skyTop: Color,
    val skyMid: Color,
    val skyBottom: Color,
    val filterGlow: Color,
    val accentColor: Color,
    val cardAlpha: Float = 0.16f
)

/**
 * 根据 [WeatherCondition] 返回专属的大气滤镜配色方案。
 */
fun atmosphereFor(condition: WeatherCondition): WeatherAtmosphere = when (condition) {
    WeatherCondition.SUNNY -> WeatherAtmosphere(
        skyTop = Color(0xFF2171E5),
        skyMid = Color(0xFF4F9CF9),
        skyBottom = Color(0xFF8CC5FF),
        filterGlow = Color(0x66FFE4A1),
        accentColor = Color(0xFFFFD166)
    )
    WeatherCondition.CLEAR_NIGHT -> WeatherAtmosphere(
        skyTop = Color(0xFF0A1229),
        skyMid = Color(0xFF192849),
        skyBottom = Color(0xFF334B72),
        filterGlow = Color(0x448AB4F8),
        accentColor = Color(0xFF93C5FD),
        cardAlpha = 0.14f
    )
    WeatherCondition.CLOUDY -> WeatherAtmosphere(
        skyTop = Color(0xFF3D7DC9),
        skyMid = Color(0xFF669EDB),
        skyBottom = Color(0xFF97BEE7),
        filterGlow = Color(0x55FFFFFF),
        accentColor = Color(0xFF7DD3FC)
    )
    WeatherCondition.OVERCAST -> WeatherAtmosphere(
        skyTop = Color(0xFF56687C),
        skyMid = Color(0xFF708398),
        skyBottom = Color(0xFF90A0B2),
        filterGlow = Color(0x40DCE6F2),
        accentColor = Color(0xFF67E8F9)
    )
    WeatherCondition.RAINY -> WeatherAtmosphere(
        skyTop = Color(0xFF2D3E50),
        skyMid = Color(0xFF43586E),
        skyBottom = Color(0xFF60778F),
        filterGlow = Color(0x3893C5FD),
        accentColor = Color(0xFF38BDF8)
    )
    WeatherCondition.THUNDERSTORM -> WeatherAtmosphere(
        skyTop = Color(0xFF1B2433),
        skyMid = Color(0xFF2D3A4F),
        skyBottom = Color(0xFF475569),
        filterGlow = Color(0x44C4B5FD),
        accentColor = Color(0xFFA78BFA),
        cardAlpha = 0.14f
    )
    WeatherCondition.SNOWY -> WeatherAtmosphere(
        skyTop = Color(0xFF4F657E),
        skyMid = Color(0xFF758DA6),
        skyBottom = Color(0xFFAEC0D2),
        filterGlow = Color(0x55F0F9FF),
        accentColor = Color(0xFFE0F2FE)
    )
    WeatherCondition.FOGGY -> WeatherAtmosphere(
        skyTop = Color(0xFF6E7782),
        skyMid = Color(0xFF8E96A0),
        skyBottom = Color(0xFFB4BBC2),
        filterGlow = Color(0x4DF1F5F9),
        accentColor = Color(0xFFCBD5E1)
    )
}

/**
 * 在两种气象滤镜之间执行平滑颜色插值（驱动 HorizontalPager 滑动时的无缝天空融变）。
 */
fun lerpAtmosphere(
    start: WeatherAtmosphere,
    stop: WeatherAtmosphere,
    fraction: Float
): WeatherAtmosphere {
    val t = fraction.coerceIn(0f, 1f)
    return WeatherAtmosphere(
        skyTop = lerp(start.skyTop, stop.skyTop, t),
        skyMid = lerp(start.skyMid, stop.skyMid, t),
        skyBottom = lerp(start.skyBottom, stop.skyBottom, t),
        filterGlow = lerp(start.filterGlow, stop.filterGlow, t),
        accentColor = lerp(start.accentColor, stop.accentColor, t),
        cardAlpha = start.cardAlpha + (stop.cardAlpha - start.cardAlpha) * t
    )
}

/**
 * 将统一天气状态映射为 Material 矢量天气图标。
 */
fun weatherIconFor(condition: WeatherCondition): ImageVector = when (condition) {
    WeatherCondition.SUNNY -> Icons.Rounded.WbSunny
    WeatherCondition.CLEAR_NIGHT -> Icons.Rounded.NightsStay
    WeatherCondition.CLOUDY -> Icons.Rounded.FilterDrama
    WeatherCondition.OVERCAST -> Icons.Rounded.Cloud
    WeatherCondition.RAINY -> Icons.Rounded.WaterDrop
    WeatherCondition.THUNDERSTORM -> Icons.Rounded.Thunderstorm
    WeatherCondition.SNOWY -> Icons.Rounded.AcUnit
    WeatherCondition.FOGGY -> Icons.Rounded.Grain
}

/**
 * 为天气图标提供语义化柔和着色。
 */
fun weatherIconTint(condition: WeatherCondition): Color = when (condition) {
    WeatherCondition.SUNNY -> Color(0xFFFFD66B)
    WeatherCondition.CLEAR_NIGHT -> Color(0xFFE2E8F0)
    WeatherCondition.CLOUDY -> Color(0xFFFFFFFF)
    WeatherCondition.OVERCAST -> Color(0xFFE2E8F0)
    WeatherCondition.RAINY -> Color(0xFF7DD3FC)
    WeatherCondition.THUNDERSTORM -> Color(0xFFFDE047)
    WeatherCondition.SNOWY -> Color(0xFFE0F2FE)
    WeatherCondition.FOGGY -> Color(0xFFE2E8F0)
}
