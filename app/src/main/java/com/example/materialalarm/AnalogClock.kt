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
    val hour = time.hour
    val minute = time.minute
    val second = time.second + time.nano / 1_000_000_000f

    val secondAngle = second * 6f - 90f
    val minuteAngle = (minute + second / 60f) * 6f - 90f
    val hourAngle = ((hour % 12) + minute / 60f) * 30f - 90f

    Canvas(modifier = modifier) {
        val r = min(size.width, size.height) / 2f
        val c = Offset(size.width / 2f, size.height / 2f)
        val unit = r / 100f

        fun polar(angleDeg: Float, length: Float): Offset {
            val rad = angleDeg * PI / 180.0
            return Offset(
                x = c.x + (cos(rad) * length).toFloat(),
                y = c.y + (sin(rad) * length).toFloat()
            )
        }

        // Фон и обводка
        if (style != 1) {
            drawCircle(color = surfaceColor.copy(alpha = 0.55f), radius = r, center = c)
        }
        val ringColor = when (style) {
            1 -> onSurfaceColor.copy(alpha = 0.25f)
            2 -> primaryColor.copy(alpha = 0.85f)
            else -> onSurfaceColor.copy(alpha = 0.15f)
        }
        drawCircle(
            color = ringColor,
            radius = r - unit * 3f,
            center = c,
            style = Stroke(width = if (style == 2) unit * 4f else unit * 2.5f)
        )

        // Деления
        val majorColor = if (style == 2) primaryColor else onSurfaceColor
        val minorColor = onSurfaceColor.copy(alpha = if (style == 1) 0.18f else 0.35f)
        for (i in 0 until 60) {
            val isMajor = i % 5 == 0
            if (style == 1 && !isMajor) continue
            val angle = i * 6f - 90f
            val outer = r - unit * 8f
            val inner = when {
                isMajor && (i % 15 == 0) -> r - unit * 19f
                isMajor -> r - unit * 15f
                else -> r - unit * 12f
            }
            drawLine(
                color = if (isMajor) majorColor else minorColor,
                start = polar(angle, inner),
                end = polar(angle, outer),
                strokeWidth = when {
                    i % 15 == 0 -> unit * (if (style == 2) 4.5f else 3.5f)
                    isMajor -> unit * 2.5f
                    else -> unit * 1.2f
                },
                cap = StrokeCap.Round
            )
        }

        // Часовая стрелка
        drawLine(
            color = onSurfaceColor,
            start = c,
            end = polar(hourAngle, r * 0.48f),
            strokeWidth = unit * (if (style == 1) 5f else 7.5f),
            cap = StrokeCap.Round
        )

        // Минутная стрелка
        drawLine(
            color = onSurfaceColor,
            start = c,
            end = polar(minuteAngle, r * 0.70f),
            strokeWidth = unit * (if (style == 1) 3.5f else 5f),
            cap = StrokeCap.Round
        )

        // Секундная стрелка
        val secColor = if (style == 2) MaterialTheme.colorScheme.tertiary else primaryColor
        drawLine(
            color = secColor,
            start = polar(secondAngle + 180f, r * 0.14f),
            end = polar(secondAngle, r * 0.78f),
            strokeWidth = unit * (if (style == 2) 2.8f else 2f),
            cap = StrokeCap.Round
        )

        // Центральный штифт
        drawCircle(color = secColor, radius = unit * 4.5f, center = c)
        drawCircle(color = surfaceColor, radius = unit * 1.8f, center = c)
    }
}
