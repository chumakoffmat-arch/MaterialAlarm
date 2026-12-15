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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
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
fun AppBackground(settings: AppSettings, phase: Float, sheenPhase: Float = 0f, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val dark = MaterialTheme.colorScheme.onSurface.luminance() > 0.5f || MaterialTheme.colorScheme.onBackground.luminance() > 0.5f
    when (settings.wallpaperType) {
        "static" -> {
            val bitmap by produceState<ImageBitmap?>(null, settings.wallpaperUri) {
                value = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(Uri.parse(settings.wallpaperUri))?.use {
                            BitmapFactory.decodeStream(it)?.asImageBitmap()
                        }
                    }.getOrNull()
                }
            }
            Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                if (bitmap != null) {
                    Image(bitmap!!, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    Box(Modifier.fillMaxSize().background(if (dark) Color.Black.copy(0.42f) else Color.White.copy(0.18f)))
                } else if (settings.liquidGlass) LiquidGlassBackground(phase)
            }
        }
        "live" -> LiveWallpaperBackground(settings.liveWallpaperStyle, phase)
        else -> if (settings.liquidGlass) LiquidGlassBackground(phase)
        else Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
    }
}

@Composable
fun LiveWallpaperBackground(style: Int, phase: Float, modifier: Modifier = Modifier) {
    val dark = MaterialTheme.colorScheme.onSurface.luminance() > 0.5f
    val base = when (style) {
        1 -> if (dark) Color(0xFF031B2E) else Color(0xFFDDF3FF)
        2 -> Color(0xFF05060E)
        3 -> if (dark) Color(0xFF1A0B2E) else Color(0xFFFFE0EC)
        4 -> Color(0xFF020A04)
        5 -> if (dark) Color(0xFF1B1F3B) else Color(0xFFF7F4FF)
        6 -> if (dark) Color(0xFF030814) else Color(0xFFEAF6FF)
        else -> if (dark) Color(0xFF070414) else Color(0xFFF2ECFF)
    }
    Canvas(modifier.fillMaxSize()) {
        val w = size.width; val h = size.height
        drawRect(base)
        when (style) {
            1 -> {
                val cols = if (dark) listOf(Color(0xFF0A4D8C), Color(0xFF0077B6), Color(0xFF00B4D8), Color(0xFF90E0EF))
                else listOf(Color(0xFF48CAE4), Color(0xFF00B4D8), Color(0xFF0096C7), Color(0xFFCAF0F8))
                cols.forEachIndexed { idx, color ->
                    val p = Path(); val bl = h * (0.38f + idx * 0.13f); val amp = h * (0.045f + idx * 0.008f)
                    val freq = (2.2f + idx * 0.7f) * PI.toFloat() / w; val sp = phase * (1f + idx * 0.25f) + idx * 1.3f
                    p.moveTo(0f, h); var x = 0f
                    while (x <= w) { p.lineTo(x, bl + sin(x * freq + sp) * amp + cos(x * freq * 0.5f - sp * 0.7f) * amp * 0.35f); x += w / 60f }
                    p.lineTo(w, h); p.close(); drawPath(p, color.copy(alpha = 0.35f + idx * 0.05f))
                }
            }
            2 -> {
                val n1 = Color(0xFF6C3BFF).copy(0.3f); val n2 = Color(0xFF00D2FF).copy(0.22f); val n3 = Color(0xFFFF3D8B).copy(0.18f)
                listOf(n1 to Offset(w * (0.3f + 0.1f * cos(phase)), h * 0.3f), n2 to Offset(w * (0.75f + 0.08f * sin(phase)), h * 0.55f), n3 to Offset(w * 0.45f, h * (0.8f + 0.05f * cos(phase * 1.2f)))).forEach { (col, off) ->
                    drawCircle(Brush.radialGradient(listOf(col, Color.Transparent), off, w * 0.6f), w * 0.6f, off)
                }
                val rnd = Random(2026)
                repeat(100) {
                    val p = rnd.nextFloat() * 6.28f
                    drawCircle(Color.White.copy(0.35f + 0.65f * ((sin(phase * 2.5f + p) + 1f) / 2f)), 0.6f + rnd.nextFloat() * 2f, Offset(rnd.nextFloat() * w, rnd.nextFloat() * h))
                }
            }
            3 -> {
                drawRect(Brush.verticalGradient(listOf(if (dark) Color(0xFF1A0B2E) else Color(0xFFFFE0EC), if (dark) Color(0xFF7A1E48) else Color(0xFFFFA07A), if (dark) Color(0xFFFF8C42) else Color(0xFFFFD180))))
                val sy = h * (0.68f + 0.02f * sin(phase))
                drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF3B0), Color(0xFFFFB347).copy(0.4f), Color.Transparent), Offset(w * 0.5f, sy), w * 0.45f), w * 0.45f, Offset(w * 0.5f, sy))
            }
            4 -> {
                drawRect(Color(0xFF020A04)); val cols = 28; val cw = w / cols
                for (c in 0 until cols) {
                    val sd = c * 97 + 13; val y = ((phase * (0.35f + (sd % 7) * 0.08f) + (sd % 11) * 0.13f) % 1.2f) - 0.1f
                    drawRect(Color(0xFF39FF14).copy(0.35f + 0.55f * ((sd % 5) / 4f)), Offset(c * cw + cw * 0.38f, y * h - 42f), Size(cw * 0.24f, 42f))
                }
            }
            5 -> {
                val sh = 0.5f + 0.5f * sin(phase * 0.5f)
                drawRect(Brush.linearGradient(listOf(if (dark) Color(0xFF1B1F3B) else Color(0xFFF7F4FF), if (dark) Color(0xFF2B3F6B) else Color(0xFFE8F0FF), if (dark) Color(0xFF4A2B6B) else Color(0xFFFFF0F7)), Offset(0f, 0f), Offset(w * (0.9f + 0.2f * sh), h)))
            }
            6 -> {
                drawRect(if (dark) Color(0xFF030814) else Color(0xFFEAF6FF))
                listOf(Color(0xFF00FFA3) to 0.22f, Color(0xFF00D2FF) to 0.38f, Color(0xFF9D7BFF) to 0.55f).forEachIndexed { idx, (col, yb) ->
                    val p = Path(); val amp = h * 0.08f; val freq = (1.5f + idx * 0.5f) * PI.toFloat() / w; val sp = phase * (0.8f + idx * 0.2f) + idx * 1.7f
                    p.moveTo(0f, h * yb); var x = 0f
                    while (x <= w) { p.lineTo(x, h * yb + sin(x * freq + sp) * amp); x += w / 50f }
                    p.lineTo(w, h); p.lineTo(0f, h); p.close()
                    drawPath(p, Brush.verticalGradient(listOf(col.copy(0.55f), Color.Transparent), h * (yb - 0.1f), h))
                }
            }
            else -> {
                val c1 = if (dark) Color(0xFF6C3BFF) else Color(0xFF9D7BFF)
                val c2 = if (dark) Color(0xFF00D2FF) else Color(0xFF54C8FF)
                val c3 = if (dark) Color(0xFFFF3D8B) else Color(0xFFFF88B8)
                val c4 = if (dark) Color(0xFF00FFA3) else Color(0xFF7FFFD4)
                fun blob(cx: Float, cy: Float, rad: Float, col: Color, a: Float) = drawCircle(Brush.radialGradient(listOf(col.copy(a), Color.Transparent), Offset(cx, cy), rad), rad, Offset(cx, cy))
                blob(w * (0.25f + 0.14f * cos(phase)), h * (0.25f + 0.10f * sin(phase)), w * 0.68f, c1, if (dark) 0.8f else 0.55f)
                blob(w * (0.8f + 0.10f * sin(phase * 0.9f)), h * (0.3f + 0.12f * cos(phase * 1.2f)), w * 0.62f, c2, if (dark) 0.68f else 0.5f)
                blob(w * (0.55f + 0.16f * sin(phase * 0.7f + 1f)), h * (0.72f + 0.08f * cos(phase)), w * 0.7f, c3, if (dark) 0.58f else 0.42f)
                blob(w * (0.15f + 0.12f * cos(phase * 1.3f)), h * (0.82f + 0.08f * sin(phase * 0.8f)), w * 0.58f, c4, if (dark) 0.45f else 0.35f)
            }
        }
    }
}

private data class SnowFlake(var x: Float, var y: Float, val speed: Float, val radius: Float, val drift: Float, val swayFreq: Float, val phase: Float, val alpha: Float)

@Composable
fun SnowOverlay(intensity: Int = 1, speedLevel: Int = 1, sizeLevel: Int = 1, modifier: Modifier = Modifier) {
    val count = when (intensity) { 0 -> 55; 2 -> 170; else -> 105 }
    val speedMult = when (speedLevel) { 0 -> 0.55f; 2 -> 1.6f; else -> 1f }
    val sizeMult = when (sizeLevel) { 0 -> 0.7f; 2 -> 1.4f; else -> 1f }
    val flakes = remember(intensity, speedLevel, sizeLevel) {
        val rnd = Random(intensity * 1337L + speedLevel * 31L + sizeLevel * 17L + 42L)
        MutableList(count) {
            SnowFlake(rnd.nextFloat(), rnd.nextFloat(), (0.06f + rnd.nextFloat() * 0.16f) * speedMult, 1.2f + rnd.nextFloat() * 2.8f, -0.03f + rnd.nextFloat() * 0.06f, 0.8f + rnd.nextFloat() * 2.2f, rnd.nextFloat() * 6.28f, 0.45f + rnd.nextFloat() * 0.55f)
        }
    }
    var frame by remember { mutableLongStateOf(0L) }
    var elapsed by remember { mutableFloatStateOf(0f) }
    val rnd = remember { Random() }
    LaunchedEffect(intensity, speedLevel, sizeLevel) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last == 0L) last = now
                val dt = ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
                last = now; elapsed += dt
                for (f in flakes) {
                    f.y += f.speed * dt; f.x += (f.drift + sin(elapsed * f.swayFreq + f.phase) * 0.04f) * dt
                    if (f.y > 1.05f) { f.y = -0.05f; f.x = rnd.nextFloat() }
                    if (f.x < -0.05f) f.x = 1.05f
                    if (f.x > 1.05f) f.x = -0.05f
                }
                frame++
            }
        }
    }
    Canvas(modifier) {
        @Suppress("UNUSED_VARIABLE") val _f = frame
        val w = size.width; val h = size.height; val minDim = min(w, h)
        for (f in flakes) {
            val r = f.radius * (minDim / 420f).coerceIn(0.8f, 2.2f) * sizeMult
            val c = Offset(f.x * w, f.y * h)
            drawCircle(Color.Black.copy(0.12f), r * 1.15f, Offset(c.x + r * 0.3f, c.y + r * 0.5f))
            drawCircle(Color.White.copy(f.alpha), r, c)
        }
    }
}
