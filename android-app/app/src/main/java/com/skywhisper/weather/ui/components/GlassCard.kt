package com.skywhisper.weather.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 兼容 Android 11 (API 30) 的高颜值模拟毛玻璃卡片容器（负责人：成员 A）。
 * 通过半透明底色 + 垂直微光高光描边，在 API 30 上无需 RenderEffect 也能实现通透玻璃质感与 60fps 流畅滚动。
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    backgroundColor: Color = Color.White.copy(alpha = 0.16f),
    borderAlphaTop: Float = 0.34f,
    borderAlphaBottom: Float = 0.08f,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape: Shape = RoundedCornerShape(cornerRadius)
    val borderBrush = Brush.verticalGradient(
        listOf(
            Color.White.copy(alpha = borderAlphaTop),
            Color.White.copy(alpha = borderAlphaBottom)
        )
    )
    val finalModifier = if (onClick != null) {
        modifier.bouncyClickable(onClick = onClick)
    } else {
        modifier
    }

    Surface(
        modifier = finalModifier,
        shape = shape,
        color = backgroundColor,
        border = BorderStroke(0.8.dp, borderBrush)
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

/**
 * 悬浮玻璃胶囊组件（用于 AQI/UV 徽章、AI 一句话提示条、顶部切换胶囊）。
 */
@Composable
fun GlassPill(
    modifier: Modifier = Modifier,
    backgroundColor: Color = Color.White.copy(alpha = 0.18f),
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val finalModifier = if (onClick != null) {
        modifier.bouncyClickable(onClick = onClick)
    } else {
        modifier
    }
    Surface(
        modifier = finalModifier,
        shape = RoundedCornerShape(999.dp),
        color = backgroundColor,
        border = BorderStroke(
            0.8.dp,
            Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.36f), Color.White.copy(alpha = 0.10f))
            )
        )
    ) {
        Box(
            modifier = Modifier.padding(contentPadding),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

/**
 * 顶部导航用圆形毛玻璃按钮（带弹簧按压缩放微动效）。
 */
@Composable
fun GlassCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    backgroundColor: Color = Color.White.copy(alpha = 0.20f),
    content: @Composable BoxScope.() -> Unit
) {
    Surface(
        modifier = modifier
            .size(size)
            .bouncyClickable(onClick = onClick),
        shape = CircleShape,
        color = backgroundColor,
        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.35f))
    ) {
        Box(contentAlignment = Alignment.Center, content = content)
    }
}

/**
 * 为任意可点击元素附加阻尼弹簧按压缩放效果（提升交互精致感）。
 */
fun Modifier.bouncyClickable(
    pressedScale: Float = 0.95f,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bouncy_scale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
}
