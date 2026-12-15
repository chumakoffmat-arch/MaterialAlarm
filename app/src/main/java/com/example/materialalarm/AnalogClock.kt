package com.example.materialalarm

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import java.time.ZonedDateTime
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun AnalogClock(
    time: ZonedDateTime,
    modifier: Modifier = Modifier,
    style: Int = 0,
    primaryColor: Color = MaterialTheme.colorScheme.primary,
    surfaceColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    onSurfaceColor: Color = MaterialTheme.colorScheme.onSurface
) {
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val secColor = if (style == 2) tertiaryColor else primaryColor
    val h = time.hour
    val m = time.minute
    val s = time.second + time.nano / 1_000_000_000f
    val secA = s * 6f - 90f
    val minA = (m + s / 60f) * 6f - 90f
    val hourA = ((h % 12) + m / 60f) * 30f - 90f

    Canvas(modifier = modifier) {
        val r = min(size.width, size.height) / 2f
        val c = Offset(size.width / 2f, size.height / 2f)
        val u = r / 100f
        fun polar(angleDeg: Float, length: Float): Offset {
            val rad = angleDeg * PI / 180.0
            return Offset(c.x + (cos(rad) * length).toFloat(), c.y + (sin(rad) * length).toFloat())
        }
        val minimal = style == 1
        val neon = style == 2
        val bold = style == 3
        val thin = style == 4

        if (!minimal && !thin) drawCircle(surfaceColor.copy(alpha = if (neon) 0.35f else 0.55f), r, c)
        val ringColor = when {
            thin -> onSurfaceColor.copy(alpha = 0.18f)
            minimal -> onSurfaceColor.copy(alpha = 0.25f)
            neon -> primaryColor.copy(alpha = 0.85f)
            bold -> onSurfaceColor.copy(alpha = 0.75f)
            else -> onSurfaceColor.copy(alpha = 0.15f)
        }
        drawCircle(ringColor, r - u * 3f, c, style = Stroke(u * when { neon -> 4f; bold -> 4.5f; thin -> 1.2f; else -> 2.5f }))

        val majorColor = if (neon) primaryColor else onSurfaceColor
        val minorColor = onSurfaceColor.copy(alpha = if (minimal || thin) 0.16f else 0.35f)
        for (i in 0 until 60) {
            val isMajor = i % 5 == 0
            if ((minimal || thin) && !isMajor) continue
            val angle = i * 6f - 90f
            val outer = r - u * 8f
            val inner = if (isMajor && i % 15 == 0) r - u * 19f else if (isMajor) r - u * 15f else r - u * 12f
            drawLine(
                if (isMajor) majorColor else minorColor,
                polar(angle, inner), polar(angle, outer),
                strokeWidth = u * when {
                    i % 15 == 0 -> if (neon) 4.5f else if (bold) 5f else if (thin) 1.5f else 3.5f
                    isMajor -> if (bold) 3.5f else if (thin) 1.2f else 2.5f
                    else -> 1.2f
                },
                cap = StrokeCap.Round
            )
        }
        drawLine(onSurfaceColor, c, polar(hourA, r * if (bold) 0.52f else 0.48f), u * when { thin -> 3f; minimal -> 5f; bold -> 10f; else -> 7.5f }, cap = StrokeCap.Round)
        drawLine(onSurfaceColor, c, polar(minA, r * if (bold) 0.74f else 0.70f), u * when { thin -> 2.2f; minimal -> 3.5f; bold -> 7f; else -> 5f }, cap = StrokeCap.Round)
        if (!thin) drawLine(secColor, polar(secA + 180f, r * 0.14f), polar(secA, r * 0.78f), u * if (neon) 2.8f else 2f, cap = StrokeCap.Round)
        drawCircle(secColor, u * if (bold) 5.5f else 4.5f, c)
        drawCircle(surfaceColor, u * 1.8f, c)
    }
}
