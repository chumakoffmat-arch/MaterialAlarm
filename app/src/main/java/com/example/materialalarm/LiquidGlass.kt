package com.example.materialalarm

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

val LocalLiquidGlass = staticCompositionLocalOf { false }
val LocalGlassSheenPhase = staticCompositionLocalOf { 0f }
val LocalGlassAlpha = staticCompositionLocalOf { 1 }

@Composable
fun LiquidGlassBackground(phase: Float, modifier: Modifier = Modifier) {
    val dark = MaterialTheme.colorScheme.onSurface.luminance() > 0.5f
    val baseColor = if (dark) Color(0xFF060812) else Color(0xFFEEF2FF)
    val c1 = if (dark) Color(0xFF6C3BFF) else Color(0xFF9D7BFF)
    val c2 = if (dark) Color(0xFF00D2FF) else Color(0xFF54C8FF)
    val c3 = if (dark) Color(0xFFFF3D8B) else Color(0xFFFF88B8)
    val c4 = if (dark) Color(0xFFFFB84D) else Color(0xFFFFC978)
    val c5 = if (dark) Color(0xFF00FFA3) else Color(0xFF7FFFD4)

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(color = baseColor)
            val w = size.width
            val h = size.height
            fun blob(cx: Float, cy: Float, radius: Float, color: Color, alpha: Float) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(color.copy(alpha = alpha), color.copy(alpha = alpha * 0.45f), Color.Transparent),
                        center = Offset(cx, cy), radius = radius
                    ),
                    radius = radius, center = Offset(cx, cy)
                )
            }
            blob(w * (0.25f + 0.12f * cos(phase)), h * (0.22f + 0.10f * sin(phase * 1.1f)), w * 0.65f, c1, if (dark) 0.78f else 0.55f)
            blob(w * (0.78f + 0.10f * sin(phase * 0.9f)), h * (0.28f + 0.12f * cos(phase * 1.2f)), w * 0.60f, c2, if (dark) 0.68f else 0.50f)
            blob(w * (0.55f + 0.15f * sin(phase * 0.7f + 1f)), h * (0.68f + 0.08f * cos(phase)), w * 0.68f, c3, if (dark) 0.58f else 0.42f)
            blob(w * (0.18f + 0.10f * cos(phase * 1.3f)), h * (0.80f + 0.08f * sin(phase * 0.8f)), w * 0.55f, c4, if (dark) 0.48f else 0.36f)
            blob(w * (0.85f + 0.08f * sin(phase * 1.4f)), h * (0.75f + 0.10f * cos(phase * 1.1f)), w * 0.52f, c5, if (dark) 0.42f else 0.32f)
        }
    }
}

@Composable
fun Modifier.liquidGlassSurface(
    active: Boolean = true,
    shape: Shape = RoundedCornerShape(28.dp),
    tint: Color = MaterialTheme.colorScheme.surfaceContainerHigh
): Modifier {
    if (!active) return this
    val dark = MaterialTheme.colorScheme.onSurface.luminance() > 0.5f
    val sheen = LocalGlassSheenPhase.current
    val alphaMult = when (LocalGlassAlpha.current) { 0 -> 0.65f; 2 -> 1.35f; else -> 1f }
    fun a(base: Float): Float = (base * alphaMult).coerceIn(0f, 1f)
    return this
        .shadow(18.dp, shape, false, ambientColor = tint.copy(alpha = a(0.35f)), spotColor = tint.copy(alpha = a(0.45f)))
        .clip(shape)
        .background(
            Brush.linearGradient(
                if (dark) listOf(
                    Color.White.copy(alpha = a(0.24f)), tint.copy(alpha = a(0.32f)),
                    Color.White.copy(alpha = a(0.08f)), tint.copy(alpha = a(0.22f))
                ) else listOf(
                    Color.White.copy(alpha = a(0.65f)), tint.copy(alpha = a(0.35f)),
                    Color.White.copy(alpha = a(0.40f)), tint.copy(alpha = a(0.22f))
                )
            )
        )
        .border(
            1.2.dp,
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = a(if (dark) 0.72f else 0.95f)),
                    Color.White.copy(alpha = a(0.10f)),
                    tint.copy(alpha = a(0.45f)),
                    Color.White.copy(alpha = a(0.45f))
                )
            ),
            shape
        )
        .drawWithContent {
            drawContent()
            val w = size.width
            val h = size.height
            val bandW = w * 0.35f
            val x = (sheen * w) - bandW / 2f
            drawRect(
                Brush.linearGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = a(if (dark) 0.12f else 0.25f)), Color.Transparent),
                    start = Offset(x, 0f), end = Offset(x + bandW, h)
                )
            )
        }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    colors: CardColors = CardDefaults.elevatedCardColors(),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    if (!LocalLiquidGlass.current) {
        if (onClick != null) ElevatedCard(onClick, modifier, shape = shape, colors = colors, content = content)
        else ElevatedCard(modifier, shape = shape, colors = colors, content = content)
    } else {
        val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        Column(modifier.liquidGlassSurface(true, shape, colors.containerColor).then(clickMod)) { content() }
    }
}
