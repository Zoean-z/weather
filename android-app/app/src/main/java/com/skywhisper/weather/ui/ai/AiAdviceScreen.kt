package com.skywhisper.weather.ui.ai

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.skywhisper.weather.model.WeatherBundle
import com.skywhisper.weather.model.WeatherCondition
import com.skywhisper.weather.ui.components.GlassCard
import com.skywhisper.weather.ui.components.GlassCircleButton
import com.skywhisper.weather.ui.components.GlassPill
import com.skywhisper.weather.ui.components.bouncyClickable
import com.skywhisper.weather.ui.settings.displayTemp
import com.skywhisper.weather.ui.settings.tempUnitSymbol
import com.skywhisper.weather.ui.theme.weatherIconFor
import com.skywhisper.weather.ui.theme.weatherIconTint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val PreferenceTags = listOf("默认通用", "怕冷星人", "骑行通勤", "户外运动", "亲子出行")

/** 前端基于实时气象本地计算的适宜度徽章（零后端字段依赖）。 */
private data class RatingBadge(
    val label: String,
    val dotColor: Color
)

private fun computeSuitabilityRatings(bundle: WeatherBundle?): Map<String, RatingBadge> {
    val now = bundle?.now ?: return emptyMap()
    val isRainOrSnow = now.condition == WeatherCondition.RAINY ||
        now.condition == WeatherCondition.THUNDERSTORM ||
        now.condition == WeatherCondition.SNOWY
    val windNum = now.windScale.filter { it.isDigit() }.toIntOrNull() ?: 2
    val aqi = now.aqi ?: 45

    val dressBadge = when {
        now.feelsLike <= 2 -> RatingBadge("厚羽绒保暖", Color(0xFF38BDF8))
        now.feelsLike <= 12 -> RatingBadge("防风外套", Color(0xFF60A5FA))
        now.feelsLike <= 22 -> RatingBadge("轻薄舒适", Color(0xFF4ADE80))
        else -> RatingBadge("清凉透气", Color(0xFFFBBF24))
    }
    val travelBadge = when {
        isRainOrSnow -> RatingBadge("带伞慢行", Color(0xFFFB923C))
        windNum >= 4 -> RatingBadge("注意防风", Color(0xFFFACC15))
        else -> RatingBadge("适宜出行", Color(0xFF4ADE80))
    }
    val sportBadge = when {
        isRainOrSnow || aqi > 120 -> RatingBadge("推荐室内", Color(0xFFFB923C))
        now.feelsLike <= 3 || windNum >= 4 -> RatingBadge("热身防寒", Color(0xFFFACC15))
        else -> RatingBadge("适宜户外", Color(0xFF4ADE80))
    }
    val coldRisk = when {
        now.feelsLike <= 3 || (now.humidity >= 80 && now.temp <= 12) -> RatingBadge("感冒高风险", Color(0xFFFB7185))
        now.feelsLike <= 12 -> RatingBadge("注意保暖", Color(0xFFFACC15))
        else -> RatingBadge("感冒低风险", Color(0xFF4ADE80))
    }
    return mapOf(
        "dress" to dressBadge,
        "travel" to travelBadge,
        "sport" to sportBadge,
        "cold" to coldRisk
    )
}

/**
 * 大语言模型智能气象顾问页面（负责人：成员 A）。
 *
 * 交互升级（100% 复用冻结的 AiAdviceRepository 契约，无需改动后端）：
 * 1. 支持自由输入个人行程或提问（直接通过 preferenceTag 传给大模型生成专属方案）
 * 2. AI 思考流光脉冲提示 + 新建议打字机逐字平滑浮现
 * 3. 四维生活适宜度评级徽章（穿衣层级 / 出行适宜度 / 户外运动 / 感冒风险）
 * 4. 一键复制今日 AI 叮嘱方便分享
 */
@Composable
fun AiAdviceScreen(
    viewModel: AiAdviceViewModel,
    bundle: WeatherBundle?,
    weatherCondition: WeatherCondition,
    useFahrenheit: Boolean = false
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val clipboardManager = LocalClipboardManager.current
    val focusManager = LocalFocusManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var customPrompt by remember { mutableStateOf("") }
    val ratings = remember(bundle) { computeSuitabilityRatings(bundle) }
    val unit = tempUnitSymbol(useFahrenheit)

    LaunchedEffect(bundle?.city?.cityId) {
        val b = bundle ?: return@LaunchedEffect
        viewModel.bindCity(b.city.cityId)
        if (uiState.advice == null && !uiState.isGenerating) {
            viewModel.generate(b)
        }
    }

    fun submitCustomPrompt() {
        val query = customPrompt.trim()
        val b = bundle ?: return
        if (query.isEmpty()) return
        focusManager.clearFocus()
        viewModel.selectPreference(query, b)
        customPrompt = ""
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF0F172A).copy(alpha = 0.26f),
                        Color(0xFF1E3A8A).copy(alpha = 0.18f),
                        Color(0xFF0F172A).copy(alpha = 0.22f)
                    )
                )
            )
    ) {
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "AI 气象顾问",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        ratings["cold"]?.let { cold ->
                            Spacer(modifier = Modifier.width(8.dp))
                            RatingChip(badge = cold, icon = Icons.Rounded.HealthAndSafety)
                        }
                    }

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

                Spacer(modifier = Modifier.height(4.dp))

                // 当前城市气象上下文玻璃条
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
                                text = "${bundle.city.name} · ${now.text} ${displayTemp(now.temp, useFahrenheit)}$unit  |  体感 ${displayTemp(now.feelsLike, useFahrenheit)}$unit · ${now.windDir}${now.windScale}级 · AQI ${now.aqiCategory ?: "良"}",
                                color = Color.White.copy(alpha = 0.94f),
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 自由行程/需求提问玻璃输入条（直接透传至 preferenceTag，零后端改动）
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.16f),
                    border = BorderStroke(
                        0.9.dp,
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xFF7DD3FC).copy(alpha = 0.55f),
                                Color.White.copy(alpha = 0.28f)
                            )
                        )
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFFFDE047),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (customPrompt.isEmpty()) {
                                Text(
                                    text = "问问 AI，如：今晚适合夜跑吗 / 明天拍照怎么穿",
                                    color = Color.White.copy(alpha = 0.58f),
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = customPrompt,
                                onValueChange = { if (it.length <= 40) customPrompt = it },
                                singleLine = true,
                                textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                                cursorBrush = SolidColor(Color(0xFF7DD3FC)),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(onSend = { submitCustomPrompt() }),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        val canSend = customPrompt.isNotBlank() && !uiState.isGenerating && bundle != null
                        Surface(
                            modifier = Modifier
                                .size(34.dp)
                                .let { m -> if (canSend) m.bouncyClickable { submitCustomPrompt() } else m },
                            shape = CircleShape,
                            color = if (canSend) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.16f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "发送提问",
                                    tint = Color.White.copy(alpha = if (canSend) 1f else 0.5f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 快捷场景偏好标签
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

                // AI 流光思考中提示条
                AnimatedVisibility(visible = uiState.isGenerating) {
                    Column {
                        Spacer(modifier = Modifier.height(12.dp))
                        AiThinkingBanner(preferenceTag = uiState.selectedPreference)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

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
                        // 打字机逐字平滑展开计数器（仅在收到新 updatedAt 时触发）
                        val totalLen = advice.summary.length + advice.dressing.length + advice.travel.length + advice.sport.length
                        var revealedChars by remember(advice.updatedAt, advice.preferenceTag) {
                            mutableIntStateOf(0)
                        }
                        LaunchedEffect(advice.updatedAt, advice.preferenceTag) {
                            revealedChars = 0
                            while (revealedChars < totalLen) {
                                delay(14)
                                revealedChars = (revealedChars + 4).coerceAtMost(totalLen)
                            }
                        }

                        val summaryShown = advice.summary.take(revealedChars)
                        val dressStart = advice.summary.length
                        val dressShown = advice.dressing.take((revealedChars - dressStart).coerceAtLeast(0))
                        val travelStart = dressStart + advice.dressing.length
                        val travelShown = advice.travel.take((revealedChars - travelStart).coerceAtLeast(0))
                        val sportStart = travelStart + advice.travel.length
                        val sportShown = advice.sport.take((revealedChars - sportStart).coerceAtLeast(0))

                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            // 高亮一句话贴心提示 + 一键复制按钮
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                backgroundColor = Color.White.copy(alpha = 0.22f)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = Color(0xFFFDE047),
                                            modifier = Modifier.size(19.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "AI 贴心总评 · ${advice.preferenceTag}",
                                            color = Color(0xFFFDE047),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    GlassPill(
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        onClick = {
                                            val shareText = buildString {
                                                appendLine("【晴语天气 AI 建议 · ${bundle?.city?.name.orEmpty()}】")
                                                appendLine("✨ ${advice.summary}")
                                                appendLine("👕 穿衣：${advice.dressing}")
                                                appendLine("🚌 出行：${advice.travel}")
                                                append("🏃 运动：${advice.sport}")
                                            }
                                            clipboardManager.setText(AnnotatedString(shareText))
                                            scope.launch { snackbarHostState.showSnackbar("已复制今日 AI 生活建议") }
                                        }
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = "复制",
                                                tint = Color.White,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("复制", color = Color.White, fontSize = 11.sp)
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = summaryShown,
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    lineHeight = 23.sp
                                )
                            }

                            AdviceDetailCard(
                                icon = Icons.Rounded.Checkroom,
                                title = "穿衣建议",
                                body = dressShown,
                                badge = ratings["dress"]
                            )
                            AdviceDetailCard(
                                icon = Icons.Rounded.DirectionsBus,
                                title = "出行建议",
                                body = travelShown,
                                badge = ratings["travel"]
                            )
                            AdviceDetailCard(
                                icon = Icons.AutoMirrored.Rounded.DirectionsRun,
                                title = "运动建议",
                                body = sportShown,
                                badge = ratings["sport"]
                            )

                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (advice.isFallback) {
                                    "当前由本地规则引擎离线兜底生成 · 点击右上角可联网刷新"
                                } else {
                                    "由大语言模型（${advice.modelName}）结合实时气象生成 · 场景：${advice.preferenceTag}"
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

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 98.dp)
        )
    }
}

@Composable
private fun AiThinkingBanner(preferenceTag: String) {
    val transition = rememberInfiniteTransition(label = "ai_glow")
    val alpha by transition.animateFloat(
        initialValue = 0.16f,
        targetValue = 0.36f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )
    GlassPill(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = Color(0xFF38BDF8).copy(alpha = alpha),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(
                modifier = Modifier.size(14.dp),
                color = Color(0xFFFDE047),
                strokeWidth = 2.dp
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "AI 正在结合气象与「$preferenceTag」为您深度定制方案...",
                color = Color.White,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RatingChip(badge: RatingBadge, icon: ImageVector? = null) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color.Black.copy(alpha = 0.22f),
        border = BorderStroke(0.6.dp, badge.dotColor.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = badge.dotColor,
                    modifier = Modifier.size(12.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(badge.dotColor)
                )
            }
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = badge.label,
                color = Color.White.copy(alpha = 0.94f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun AdviceDetailCard(
    icon: ImageVector,
    title: String,
    body: String,
    badge: RatingBadge? = null
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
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
            if (badge != null) {
                RatingChip(badge = badge)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = body.ifEmpty { " " },
            color = Color.White.copy(alpha = 0.90f),
            fontSize = 14.sp,
            lineHeight = 21.sp
        )
    }
}
