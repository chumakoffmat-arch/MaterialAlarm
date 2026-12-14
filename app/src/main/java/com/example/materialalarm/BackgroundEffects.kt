package com.example.materialalarm

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Random
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun AppBackground(
    settings: AppSettings,
    phase: Float,
    sheenPhase: Float = 0f,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val dark = MaterialTheme.colorScheme.onSurface.luminance() > 0.5f ||
        MaterialTheme.colorScheme.onBackground.luminance() > 0.5f

    when (settings.wallpaperType) {
        "static" -> {
            val bitmap by produceState<ImageBitmap?>(initialValue = null, settings.wallpaperUri) {
                value = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(Uri.parse(settings.wallpaperUri))?.use { stream ->
                            BitmapFactory.decodeStream(stream)?.asImageBitmap()
                        }
                    }.getOrNull()
                }
            }
            Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap!!,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                if (dark) Color.Black.copy(alpha = 0.42f)
                                else Color.White.copy(alpha = 0.18f)
                            )
                    )
                } else if (settings.liquidGlass) {
                    LiquidGlassBackground(phase = phase)
                }
            }
        }

        "live" -> {
            LiveWallpaperBackground(style = settings.liveWallpaperStyle, phase = phase)
        }

        else -> {
            if (settings.liquidGlass) {
                LiquidGlassBackground(phase = phase)
            } else {
                Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
            }
        }
    }
}

@Composable
fun LiveWallpaperBackground(
    style: Int,
    phase: Float,
    modifier: Modifier = Modifier
) {
    val dark = MaterialTheme.colorScheme.onSurface.luminance() > 0.5f
    val base = when (style) {
        1 -> if (dark) Color(0xFF031B2E) else Color(0xFFDDF3FF)
        2 -> Color(0xFF05060E)
        else -> if (dark) Color(0xFF070414) else Color(0xFFF2ECFF)
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawRect(color = base)

        when (style) {
            1 -> {
                // Океан: несколько синусоидальных волн
                val waveColors = if (dark) listOf(
                    Color(0xFF0A4D8C).copy(alpha = 0.55f),
                    Color(0xFF0077B6).copy(alpha = 0.45f),
                    Color(0xFF00B4D8).copy(alpha = 0.35f),
                    Color(0xFF90E0EF).copy(alpha = 0.22f)
                ) else listOf(
                    Color(0xFF48CAE4).copy(alpha = 0.45f),
                    Color(0xFF00B4D8).copy(alpha = 0.35f),
                    Color(0xFF0096C7).copy(alpha = 0.28f),
                    Color(0xFFCAF0F8).copy(alpha = 0.40f)
                )

                waveColors.forEachIndexed { idx, color ->
                    val path = Path()
                    val baseline = h * (0.38f + idx * 0.13f)
                    val amp = h * (0.045f + idx * 0.008f)
                    val freq = (2.2f + idx * 0.7f) * PI.toFloat() / w
                    val speed = phase * (1f + idx * 0.25f) + idx * 1.3f

                    path.moveTo(0f, h)
                    var x = 0f
                    while (x <= w) {
                        val y = baseline + sin(x * freq + speed) * amp +
                            cos(x * freq * 0.5f - speed * 0.7f) * amp * 0.35f
                        path.lineTo(x, y)
                        x += w / 60f
                    }
                    path.lineTo(w, h)
                    path.close()
                    drawPath(path = path, color = color)
                }
            }

            2 -> {
                // Космос: туманность + мерцающие звёзды
                val nebula1 = Color(0xFF6C3BFF).copy(alpha = 0.30f)
                val nebula2 = Color(0xFF00D2FF).copy(alpha = 0.22f)
                val nebula3 = Color(0xFFFF3D8B).copy(alpha = 0.18f)

                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(nebula1, Color.Transparent),
                        center = Offset(w * (0.3f + 0.1f * cos(phase)), h * 0.3f),
                        radius = w * 0.65f
                    ),
                    radius = w * 0.65f,
                    center = Offset(w * (0.3f + 0.1f * cos(phase)), h * 0.3f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(nebula2, Color.Transparent),
                        center = Offset(w * (0.75f + 0.08f * sin(phase)), h * 0.55f),
                        radius = w * 0.6f
                    ),
                    radius = w * 0.6f,
                    center = Offset(w * (0.75f + 0.08f * sin(phase)), h * 0.55f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(nebula3, Color.Transparent),
                        center = Offset(w * 0.45f, h * (0.8f + 0.05f * cos(phase * 1.2f))),
                        radius = w * 0.55f
                    ),
                    radius = w * 0.55f,
                    center = Offset(w * 0.45f, h * (0.8f + 0.05f * cos(phase * 1.2f)))
                )

                val rnd = Random(2026)
                for (i in 0 until 110) {
                    val sx = rnd.nextFloat() * w
                    val sy = rnd.nextFloat() * h
                    val sr = (0.6f + rnd.nextFloat() * 2.0f)
                    val p = rnd.nextFloat() * (2f * PI.toFloat())
                    val twinkle = 0.35f + 0.65f * ((sin(phase * 2.5f + p) + 1f) / 2f)
                    drawCircle(
                        color = Color.White.copy(alpha = twinkle),
                        radius = sr,
                        center = Offset(sx, sy)
                    )
                }
            }

            else -> {
                // Аврора
                val c1 = if (dark) Color(0xFF6C3BFF) else Color(0xFF9D7BFF)
                val c2 = if (dark) Color(0xFF00D2FF) else Color(0xFF54C8FF)
                val c3 = if (dark) Color(0xFFFF3D8B) else Color(0xFFFF88B8)
                val c4 = if (dark) Color(0xFF00FFA3) else Color(0xFF7FFFD4)

                fun blob(cx: Float, cy: Float, radius: Float, color: Color, alpha: Float) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(color.copy(alpha = alpha), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = radius
                        ),
                        radius = radius,
                        center = Offset(cx, cy)
                    )
                }

                blob(w * (0.25f + 0.14f * cos(phase)), h * (0.25f + 0.10f * sin(phase)), w * 0.68f, c1, if (dark) 0.8f else 0.55f)
                blob(w * (0.8f + 0.10f * sin(phase * 0.9f)), h * (0.3f + 0.12f * cos(phase * 1.2f)), w * 0.62f, c2, if (dark) 0.68f else 0.50f)
                blob(w * (0.55f + 0.16f * sin(phase * 0.7f + 1f)), h * (0.72f + 0.08f * cos(phase)), w * 0.7f, c3, if (dark) 0.58f else 0.42f)
                blob(w * (0.15f + 0.12f * cos(phase * 1.3f)), h * (0.82f + 0.08f * sin(phase * 0.8f)), w * 0.58f, c4, if (dark) 0.45f else 0.35f)
            }
        }
    }
}

private data class SnowFlake(
    var x: Float,
    var y: Float,
    val speed: Float,
    val radius: Float,
    val drift: Float,
    val swayFreq: Float,
    val phase: Float,
    val alpha: Float
)

@Composable
fun SnowOverlay(
    intensity: Int = 1,
    modifier: Modifier = Modifier
) {
    val count = when (intensity) {
        0 -> 55
        2 -> 170
        else -> 105
    }
    val flakes = remember(intensity) {
        val rnd = Random(intensity * 1337L + 42L)
        MutableList(count) {
            SnowFlake(
                x = rnd.nextFloat(),
                y = rnd.nextFloat(),
                speed = 0.06f + rnd.nextFloat() * 0.16f,
                radius = 1.2f + rnd.nextFloat() * 2.8f,
                drift = -0.03f + rnd.nextFloat() * 0.06f,
                swayFreq = 0.8f + rnd.nextFloat() * 2.2f,
                phase = rnd.nextFloat() * (2f * PI.toFloat()),
                alpha = 0.45f + rnd.nextFloat() * 0.55f
            )
        }
    }

    var frame by remember { mutableLongStateOf(0L) }
    var elapsed by remember { mutableFloatStateOf(0f) }
    val random = remember { Random() }

    LaunchedEffect(intensity) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last == 0L) last = now
                val dt = ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
                last = now
                elapsed += dt
                for (f in flakes) {
                    f.y += f.speed * dt
                    f.x += (f.drift + sin(elapsed * f.swayFreq + f.phase) * 0.04f) * dt
                    if (f.y > 1.05f) {
                        f.y = -0.05f
                        f.x = random.nextFloat()
                    }
                    if (f.x < -0.05f) f.x = 1.05f
                    if (f.x > 1.05f) f.x = -0.05f
                }
                frame++
            }
        }
    }

    Canvas(modifier = modifier) {
        @Suppress("UNUSED_VARIABLE")
        val _f = frame
        val w = size.width
        val h = size.height
        val minDim = min(w, h)
        for (f in flakes) {
            val r = f.radius * (minDim / 420f).coerceIn(0.8f, 2.2f)
            val center = Offset(f.x * w, f.y * h)
            drawCircle(
                color = Color.Black.copy(alpha = 0.12f),
                radius = r * 1.15f,
                center = Offset(center.x + r * 0.3f, center.y + r * 0.5f)
            )
            drawCircle(
                color = Color.White.copy(alpha = f.alpha),
                radius = r,
                center = center
            )
        }
    }
}
