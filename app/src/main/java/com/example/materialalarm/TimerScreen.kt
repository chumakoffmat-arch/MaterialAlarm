package com.example.materialalarm

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.max

fun formatTimer(ms: Long): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) {
        String.format(Locale.getDefault(), "%d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.getDefault(), "%02d:%02d", m, s)
    }
}

@Composable
fun TimerScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var data by remember { mutableStateOf(TimerState.load(context)) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    var adjustHours by remember { mutableIntStateOf(0) }
    var adjustMinutes by remember { mutableIntStateOf(5) }
    var adjustSeconds by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            val fresh = TimerState.load(context)
            if (fresh != data) data = fresh
            delay(200L)
        }
    }

    val remainingMs = if (data.isRunning) {
        max(0L, data.endTimeMs - nowMs)
    } else {
        data.pausedMs
    }
    val isIdle = !data.isRunning && remainingMs <= 0L
    val manualTotal = (adjustHours * 3600L + adjustMinutes * 60L + adjustSeconds) * 1000L
    val displayMs = if (isIdle) manualTotal else remainingMs
    val progress = when {
        data.totalMs > 0L && !isIdle -> (remainingMs.toFloat() / data.totalMs.toFloat()).coerceIn(0f, 1f)
        isIdle && manualTotal > 0L -> 1f
        else -> 0f
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(8.dp))

        Box(
            modifier = Modifier.size(240.dp),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxSize(),
                strokeWidth = 14.dp,
                strokeCap = StrokeCap.Round,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                color = MaterialTheme.colorScheme.primary
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = formatTimer(displayMs),
                    fontSize = 46.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = when {
                        data.isRunning -> "Идёт отсчёт"
                        remainingMs > 0 -> "Пауза"
                        else -> "Готов к запуску"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        if (isIdle) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(1 to "1 мин", 3 to "3 мин", 5 to "5 мин").forEach { (m, label) ->
                    FilterChip(
                        selected = adjustHours == 0 && adjustMinutes == m && adjustSeconds == 0,
                        onClick = {
                            adjustHours = 0
                            adjustMinutes = m
                            adjustSeconds = 0
                        },
                        label = { Text(label, fontSize = 12.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(10 to "10 мин", 15 to "15 мин", 30 to "30 мин").forEach { (m, label) ->
                    FilterChip(
                        selected = adjustHours == 0 && adjustMinutes == m && adjustSeconds == 0,
                        onClick = {
                            adjustHours = 0
                            adjustMinutes = m
                            adjustSeconds = 0
                        },
                        label = { Text(label, fontSize = 12.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Часы", style = MaterialTheme.typography.labelSmall)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "–",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { if (adjustHours > 0) adjustHours-- }
                                .padding(10.dp)
                        )
                        Text("$adjustHours", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            "+",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { if (adjustHours < 23) adjustHours++ }
                                .padding(10.dp)
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Мин", style = MaterialTheme.typography.labelSmall)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "–",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { if (adjustMinutes > 0) adjustMinutes-- }
                                .padding(10.dp)
                        )
                        Text("$adjustMinutes", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            "+",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { if (adjustMinutes < 59) adjustMinutes++ }
                                .padding(10.dp)
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Сек", style = MaterialTheme.typography.labelSmall)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "–",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { if (adjustSeconds > 0) adjustSeconds-- }
                                .padding(10.dp)
                        )
                        Text("$adjustSeconds", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            "+",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { adjustSeconds = if (adjustSeconds >= 55) 0 else adjustSeconds + 5 }
                                .padding(10.dp)
                        )
                    }
                }
            }
        } else if (!data.isRunning && remainingMs > 0L) {
            OutlinedButton(
                onClick = {
                    val newRem = remainingMs + 60_000L
                    val newTotal = max(data.totalMs, newRem)
                    TimerState.save(
                        context,
                        data.copy(pausedMs = newRem, totalMs = newTotal)
                    )
                    data = TimerState.load(context)
                },
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("+1 минута")
            }
        }

        Spacer(Modifier.weight(1f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isIdle) {
                Button(
                    onClick = {
                        if (manualTotal > 0L) {
                            TimerState.start(context, manualTotal, manualTotal)
                            data = TimerState.load(context)
                        }
                    },
                    enabled = manualTotal > 0L,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text("Старт", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                OutlinedButton(
                    onClick = {
                        TimerState.clear(context)
                        data = TimerState.load(context)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(60.dp),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text("Сброс", fontSize = 16.sp)
                }

                Button(
                    onClick = {
                        if (data.isRunning) {
                            TimerState.pause(context)
                        } else {
                            TimerState.start(context, data.totalMs, remainingMs)
                        }
                        data = TimerState.load(context)
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .height(60.dp),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text(
                        if (data.isRunning) "Пауза" else "Продолжить",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))
    }
}
