package com.skywhisper.weather.ui.ai

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.skywhisper.weather.model.WeatherBundle
import com.skywhisper.weather.model.WeatherCondition
import com.skywhisper.weather.ui.components.GlassCard
import com.skywhisper.weather.ui.components.GlassCircleButton
import com.skywhisper.weather.ui.components.GlassPill
import com.skywhisper.weather.ui.components.WeatherBackdrop
import com.skywhisper.weather.ui.components.bouncyClickable
import com.skywhisper.weather.ui.theme.weatherIconFor
import com.skywhisper.weather.ui.theme.weatherIconTint

private val PreferenceTags = listOf("默认通用", "怕冷星人", "骑行通勤", "户外运动", "亲子出行")

/**
 * 大语言模型智能生活建议页面（负责人：成员 A）。
 *
 * 精修升级：
 * - 统一继承当前城市大气气象背景（叠加极光柔蓝渐变雾层），与天气页、实景页视觉一气呵成
 * - 顶部标题栏垂直边距（vertical = 10.dp，按钮 40.dp）与全 App 像素级对齐
 */
@Composable
fun AiAdviceScreen(
    viewModel: AiAdviceViewModel,
    bundle: WeatherBundle?,
    weatherCondition: WeatherCondition
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(bundle?.city?.cityId) {
        val b = bundle ?: return@LaunchedEffect
        viewModel.bindCity(b.city.cityId)
        if (uiState.advice == null && !uiState.isGenerating) {
            viewModel.generate(b)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 统一当前城市大气背景 + 轻柔极光深蓝滤镜层
        WeatherBackdrop(condition = weatherCondition, enableParticles = true)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF0F172A).copy(alpha = 0.28f),
                            Color(0xFF1E3A8A).copy(alpha = 0.20f),
                            Color(0xFF0F172A).copy(alpha = 0.24f)
                        )
                    )
                )
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 124.dp)
            ) {
                // 统一对齐顶部栏
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "AI 智能建议",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    GlassCircleButton(
                        onClick = { bundle?.let { viewModel.generate(it) } }
                    ) {
                        if (uiState.isGenerating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "重新生成",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                bundle?.now?.let { now ->
                    GlassPill(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = weatherIconFor(now.condition),
                                contentDescription = now.text,
                                tint = weatherIconTint(now.condition),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${bundle.city.name} · ${now.text} ${now.temp}°C  |  体感 ${now.feelsLike}°C · ${now.windDir}${now.windScale}级 · AQI ${now.aqiCategory ?: "良"}",
                                color = Color.White.copy(alpha = 0.94f),
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PreferenceTags.forEach { tag ->
                        val selected = tag == uiState.selectedPreference
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) Color.White else Color.White.copy(alpha = 0.16f),
                            modifier = Modifier.bouncyClickable(pressedScale = 0.94f) {
                                viewModel.selectPreference(tag, bundle)
                            }
                        ) {
                            Text(
                                text = tag,
                                color = if (selected) Color(0xFF1E3A8A) else Color.White.copy(alpha = 0.90f),
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                AnimatedContent(
                    targetState = uiState.advice,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "ai_advice_content"
                ) { advice ->
                    if (advice == null) {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 36.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(28.dp))
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "正在结合实时气象为您生成专属建议...",
                                        color = Color.White.copy(alpha = 0.85f),
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                backgroundColor = Color.White.copy(alpha = 0.22f)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = Color(0xFFFDE047),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "一句话贴心提示",
                                        color = Color(0xFFFDE047),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = advice.summary,
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    lineHeight = 23.sp
                                )
                            }

                            AdviceDetailCard(
                                icon = Icons.Rounded.Checkroom,
                                title = "穿衣建议",
                                body = advice.dressing
                            )
                            AdviceDetailCard(
                                icon = Icons.Rounded.DirectionsBus,
                                title = "出行建议",
                                body = advice.travel
                            )
                            AdviceDetailCard(
                                icon = Icons.AutoMirrored.Rounded.DirectionsRun,
                                title = "运动建议",
                                body = advice.sport
                            )

                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (advice.isFallback) {
                                    "当前由本地规则引擎离线兜底生成 · 点击右上角可联网刷新"
                                } else {
                                    "由大语言模型（${advice.modelName}）实时生成 · 偏好：${advice.preferenceTag}"
                                },
                                color = Color.White.copy(alpha = 0.65f),
                                fontSize = 11.sp,
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            )
                        }
                    }
                }

                uiState.errorMessage?.let { err ->
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = err,
                        color = Color(0xFFFCA5A5),
                        fontSize = 12.sp,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }
        }
    }
}

@Composable
private fun AdviceDetailCard(
    icon: ImageVector,
    title: String,
    body: String
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = Color(0xFFBAE6FD),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = body,
            color = Color.White.copy(alpha = 0.88f),
            fontSize = 14.sp,
            lineHeight = 21.sp
        )
    }
}
