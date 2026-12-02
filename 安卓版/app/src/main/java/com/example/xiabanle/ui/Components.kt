package com.example.xiabanle.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.xiabanle.ui.TechColors.Border
import com.example.xiabanle.ui.TechColors.Cyan

/** 科技感背景：细网格 + 顶部径向光晕（配色随主题切换）。 */
@Composable
fun TechBackdrop(modifier: Modifier = Modifier) {
    val palette = LocalThemePalette.current
    Canvas(modifier = modifier) {
        val step = 44f
        var x = 0f
        while (x < size.width) {
            drawLine(
                color = palette.grid,
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = 1f,
            )
            x += step
        }
        var y = 0f
        while (y < size.height) {
            drawLine(
                color = palette.grid,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1f,
            )
            y += step
        }
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.glow1, palette.glow1.copy(alpha = 0f)),
                center = Offset(size.width * 0.15f, 0f),
                radius = size.width * 0.9f,
            ),
            radius = size.width * 0.9f,
            center = Offset(size.width * 0.15f, 0f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.glow2, palette.glow2.copy(alpha = 0f)),
                center = Offset(size.width * 0.95f, size.height * 0.25f),
                radius = size.width * 0.7f,
            ),
            radius = size.width * 0.7f,
            center = Offset(size.width * 0.95f, size.height * 0.25f),
        )
    }
}

/** 带发光边框的面板。 */
@Composable
fun TechPanel(
    modifier: Modifier = Modifier,
    glow: Color = Cyan,
    content: @Composable () -> Unit,
) {
    val palette = LocalThemePalette.current
    val shape = RoundedCornerShape(palette.radius)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(palette.cardA, palette.cardB)
                )
            )
            .border(1.dp, palette.border.copy(alpha = 0.9f), shape)
            .drawBehind {
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(glow.copy(alpha = 0.12f), Color.Transparent)
                    ),
                    cornerRadius = CornerRadius(palette.radius.toPx()),
                )
            },
    ) { content() }
}

/** 顶部小标签：◤ SECTION TITLE */
@Composable
fun SectionLabel(text: String, color: Color = Cyan, modifier: Modifier = Modifier) {
    Box(modifier = modifier) {
        Text(
            text = "▸ $text",
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp,
        )
    }
}

/** 呼吸的状态点。 */
@Composable
fun PulseDot(color: Color, active: Boolean = true) {
    val transition = rememberInfiniteTransition(label = "pulse")
    val alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "alpha",
    )
    val scale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "scale",
    )
    Canvas(modifier = Modifier.height(12.dp).fillMaxWidth(0.04f)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        drawCircle(color = color.copy(alpha = 0.3f * if (active) alpha else 0.3f), radius = 10f * scale)
        drawCircle(color = color.copy(alpha = if (active) 1f else 0.4f), radius = 4f)
    }
}

/** 霓虹分隔线。 */
@Composable
fun NeonDivider(modifier: Modifier = Modifier, color: Color = Border) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(Color.Transparent, color, Color.Transparent)
                )
            )
    )
}

/** 可点击的科技感按钮。 */
@Composable
fun TechButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    enabled: Boolean = true,
) {
    val palette = LocalThemePalette.current
    val accent = if (primary) palette.cyan else palette.purple
    val shape = RoundedCornerShape(palette.radiusSmall)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                if (primary) Brush.horizontalGradient(listOf(palette.cyan, palette.cyanDim))
                else Brush.horizontalGradient(listOf(palette.panel, palette.panel))
            )
            .border(
                1.dp,
                if (primary) Color.Transparent else accent.copy(alpha = 0.5f),
                shape,
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = if (primary) palette.background else accent,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp,
        )
    }
}
