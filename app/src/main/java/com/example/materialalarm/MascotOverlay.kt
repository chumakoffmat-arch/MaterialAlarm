package com.example.materialalarm

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

private class MascotBody(
    val id: Int,
    var x: Float,
    var y: Float,
    var dir: Float,
    var vy: Float = 0f,
    var vx: Float = 0f,
    var isDragging: Boolean = false
)

@Composable
fun MascotOverlay(
    count: Int = 3,
    mascotUri: String = "",
    speedLevel: Int = 1,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(initialValue = null, mascotUri) {
        value = if (mascotUri.isNotBlank()) {
            withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(Uri.parse(mascotUri))?.use { stream ->
                        BitmapFactory.decodeStream(stream)?.asImageBitmap()
                    }
                }.getOrNull()
            }
        } else null
    }

    val lineColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = androidx.compose.ui.platform.LocalDensity.current
        val sizeDp = 58.dp
        val sizePx = with(density) { sizeDp.toPx() }
        val half = sizePx / 2f
        val waveAmp = with(density) { 12.dp.toPx() }
        val waveLen = with(density) { 160.dp.toPx() }
        val baseGround = with(density) { maxHeight.toPx() - 96.dp.toPx() }
        val speedMult = when (speedLevel) { 0 -> 0.6f; 2 -> 1.6f; else -> 1f }

        val safeCount = count.coerceIn(1, 4)
        val bodies = remember(safeCount, maxWidth, maxHeight) {
            val w = maxWidth.value
            val list = mutableListOf<MascotBody>()
            for (i in 0 until safeCount) {
                val startX = (w * (i + 1) / (safeCount + 1))
                list.add(
                    MascotBody(
                        id = i + 1,
                        x = startX,
                        y = 0f,
                        dir = if (i % 2 == 0) 1f else -1f
                    )
                )
            }
            list
        }

        fun groundAt(xPx: Float): Float {
            val wave = sin((xPx / waveLen) * 2f * PI.toFloat()) * waveAmp
            return baseGround + wave
        }

        LaunchedEffect(bodies, maxWidth, maxHeight) {
            bodies.forEach { b ->
                val px = b.x * density.density
                if (b.y == 0f) b.y = groundAt(px)
            }
        }

        var tick by remember { mutableLongStateOf(0L) }
        LaunchedEffect(bodies, maxWidth, maxHeight, speedLevel) {
            var lastNs = 0L
            while (true) {
                withFrameNanos { nowNs ->
                    if (lastNs == 0L) lastNs = nowNs
                    val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0f, 0.04f)
                    lastNs = nowNs
                    val wPx = maxWidth.value * density.density
                    val hPx = maxHeight.value * density.density
                    val gravity = 170f          // очень лёгкая гравитация (парят)
                    val maxFallSpeed = 320f     // низкая предельная скорость падения
                    val baseSpeed = 95f * speedMult

                    for (b in bodies) {
                        if (!b.isDragging) {
                            val ground = groundAt(b.x)
                            val inAir = b.y < ground - 3f || b.vy < -10f
                            if (inAir) {
                                b.vy = (b.vy + gravity * dt).coerceAtMost(maxFallSpeed)
                                b.y += b.vy * dt
                                b.x = (b.x + b.vx * dt).coerceIn(half + 4f, wPx - half - 4f)
                                // лёгкое сопротивление воздуха по горизонтали
                                b.vx *= (1f - 0.45f * dt).coerceIn(0.9f, 1f)

                                // верхняя граница — мягкий отскок
                                if (b.y < sizePx * 0.8f) {
                                    b.y = sizePx * 0.8f
                                    b.vy = abs(b.vy) * 0.5f
                                }
                                // касание волны
                                if (b.y >= ground) {
                                    b.y = ground
                                    if (b.vy > 130f) {
                                        b.vy = -b.vy * 0.72f
                                        b.vx *= 0.94f
                                        if (abs(b.vx) > 25f) b.dir = if (b.vx > 0) 1f else -1f
                                    } else {
                                        b.vy = 0f
                                        b.vx = 0f
                                    }
                                }
                            } else {
                                // бежит по линии
                                b.y = ground
                                b.x += b.dir * baseSpeed * dt
                                if (b.x <= half + 8f) {
                                    b.x = half + 8f
                                    b.dir = 1f
                                } else if (b.x >= wPx - half - 8f) {
                                    b.x = wPx - half - 8f
                                    b.dir = -1f
                                }
                            }
                        }
                    }
                    tick++
                }
            }
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            @Suppress("UNUSED_VARIABLE") val _t = tick
            val wPx = size.width
            val path = Path()
            var x = 0f
            while (x <= wPx) {
                val y = groundAt(x)
                if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
                x += 6f
            }
            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        bodies.forEach { body ->
            val groundNow = groundAt(body.x)
            @Suppress("UNUSED_VARIABLE") val _t = tick
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (body.x - half).roundToInt(),
                            y = (body.y - sizePx).roundToInt()
                        )
                    }
                    .size(sizeDp)
                    .pointerInput(body.id, maxWidth, maxHeight) {
                        val velocityTracker = VelocityTracker()
                        detectDragGestures(
                            onDragStart = {
                                velocityTracker.resetTracking()
                                body.isDragging = true
                                body.vy = 0f
                                body.vx = 0f
                            },
                            onDragCancel = {
                                body.isDragging = false
                            },
                            onDragEnd = {
                                val velocity = velocityTracker.calculateVelocity()
                                body.vx = velocity.x * 0.85f
                                body.vy = velocity.y * 0.85f
                                body.isDragging = false
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                val wPx = maxWidth.value * density.density
                                val hPx = maxHeight.value * density.density
                                body.x = (body.x + dragAmount.x).coerceIn(half, wPx - half)
                                body.y = (body.y + dragAmount.y).coerceIn(sizePx + 12f, hPx - 20f)
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap!!,
                        contentDescription = "Маскот",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = if (body.dir >= 0f) 1f else -1f
                                rotationZ = if (body.isDragging) sin(body.x * 0.05f) * 8f else 0f
                            }
                    )
                } else {
                    CoolCatMascot(
                        facingRight = body.dir >= 0f,
                        isDragging = body.isDragging,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
private fun CoolCatMascot(
    facingRight: Boolean,
    isDragging: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.graphicsLayer {
        scaleX = if (facingRight) 1f else -1f
    }) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h * 0.52f
        val r = w * 0.30f

        val earPathL = Path().apply {
            moveTo(cx - r * 0.85f, cy - r * 0.45f)
            lineTo(cx - r * 0.55f, cy - r * 1.25f)
            lineTo(cx - r * 0.15f, cy - r * 0.75f)
            close()
        }
        val earPathR = Path().apply {
            moveTo(cx + r * 0.85f, cy - r * 0.45f)
            lineTo(cx + r * 0.55f, cy - r * 1.25f)
            lineTo(cx + r * 0.15f, cy - r * 0.75f)
            close()
        }
        drawPath(earPathL, Color(0xFFD98236))
        drawPath(earPathR, Color(0xFFD98236))
        drawPath(
            Path().apply {
                moveTo(cx - r * 0.65f, cy - r * 0.55f)
                lineTo(cx - r * 0.5f, cy - r * 1.0f)
                lineTo(cx - r * 0.28f, cy - r * 0.7f)
                close()
            },
            Color(0xFFFFB8A8)
        )
        drawPath(
            Path().apply {
                moveTo(cx + r * 0.65f, cy - r * 0.55f)
                lineTo(cx + r * 0.5f, cy - r * 1.0f)
                lineTo(cx + r * 0.28f, cy - r * 0.7f)
                close()
            },
            Color(0xFFFFB8A8)
        )

        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFFFC078), Color(0xFFE89A4F)),
                center = Offset(cx, cy - r * 0.2f),
                radius = r * 1.2f
            ),
            radius = r,
            center = Offset(cx, cy)
        )

        drawOval(
            color = Color(0xFFFFE3C2),
            topLeft = Offset(cx - r * 0.55f, cy - r * 0.05f),
            size = Size(r * 1.1f, r * 0.78f)
        )

        val glassColor = Color(0xFF121212)
        val lensR = r * 0.30f
        drawCircle(glassColor, lensR, Offset(cx - r * 0.34f, cy - r * 0.22f))
        drawCircle(glassColor, lensR, Offset(cx + r * 0.34f, cy - r * 0.22f))
        drawLine(
            glassColor,
            Offset(cx - r * 0.08f, cy - r * 0.22f),
            Offset(cx + r * 0.08f, cy - r * 0.22f),
            strokeWidth = r * 0.12f
        )
        drawLine(
            Color.White.copy(alpha = 0.7f),
            Offset(cx - r * 0.44f, cy - r * 0.34f),
            Offset(cx - r * 0.28f, cy - r * 0.12f),
            strokeWidth = r * 0.08f
        )
        drawLine(
            Color.White.copy(alpha = 0.7f),
            Offset(cx + r * 0.24f, cy - r * 0.34f),
            Offset(cx + r * 0.40f, cy - r * 0.12f),
            strokeWidth = r * 0.08f
        )

        drawCircle(Color(0xFFFF7A8A), r * 0.09f, Offset(cx, cy + r * 0.14f))
        val smile = Path().apply {
            moveTo(cx - r * 0.22f, cy + r * 0.24f)
            quadraticBezierTo(cx, cy + r * 0.42f, cx + r * 0.22f, cy + r * 0.24f)
        }
        drawPath(smile, Color(0xFF5A3316), style = Stroke(width = r * 0.07f, cap = StrokeCap.Round))

        val chainColor = Color(0xFFFFD54F)
        val chainDark = Color(0xFFB28704)
        drawArc(
            color = chainDark,
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(cx - r * 0.85f, cy + r * 0.55f),
            size = Size(r * 1.7f, r * 0.65f),
            style = Stroke(width = r * 0.14f, cap = StrokeCap.Round)
        )
        drawArc(
            color = chainColor,
            startAngle = 25f,
            sweepAngle = 130f,
            useCenter = false,
            topLeft = Offset(cx - r * 0.82f, cy + r * 0.55f),
            size = Size(r * 1.64f, r * 0.60f),
            style = Stroke(width = r * 0.08f, cap = StrokeCap.Round)
        )
        if (isDragging) {
            drawCircle(Color.White.copy(alpha = 0.35f), r * 1.15f, Offset(cx, cy), style = Stroke(r * 0.05f))
        }
    }
}
