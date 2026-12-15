package com.example.materialalarm

import android.os.SystemClock
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Locale

fun formatStopwatch(ms: Long): String {
    val totalCentis = ms / 10
    val centis = totalCentis % 100
    val totalSec = totalCentis / 100
    val secs = totalSec % 60
    val mins = (totalSec / 60) % 60
    val hours = totalSec / 3600
    return if (hours > 0) {
        String.format(Locale.getDefault(), "%d:%02d:%02d.%02d", hours, mins, secs, centis)
    } else {
        String.format(Locale.getDefault(), "%02d:%02d.%02d", mins, secs, centis)
    }
}

@Composable
fun StopwatchScreen(modifier: Modifier = Modifier) {
    var running by remember { mutableStateOf(false) }
    var accumulatedMs by remember { mutableLongStateOf(0L) }
    var startRealtime by remember { mutableLongStateOf(0L) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var laps by remember { mutableStateOf(listOf<Long>()) }

    LaunchedEffect(running) {
        if (running) {
            while (running) {
                elapsedMs = accumulatedMs + (SystemClock.elapsedRealtime() - startRealtime)
                delay(20L)
            }
        }
    }

    val displayMs = if (running) elapsedMs else accumulatedMs
    val hasData = running || accumulatedMs > 0L || laps.isNotEmpty()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(16.dp))

        GlassCard(
            shape = RoundedCornerShape(32.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 28.dp, horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = formatStopwatch(displayMs),
                    fontSize = 52.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = when {
                        running -> "Идёт отсчёт"
                        accumulatedMs > 0L -> "Пауза"
                        else -> "Готов к запуску"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!hasData) {
                Button(
                    onClick = {
                        startRealtime = SystemClock.elapsedRealtime()
                        elapsedMs = 0L
                        running = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text("Старт", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                OutlinedButton(
                    onClick = {
                        if (running) {
                            val nowLap = accumulatedMs + (SystemClock.elapsedRealtime() - startRealtime)
                            laps = listOf(nowLap) + laps
                        } else {
                            running = false
                            accumulatedMs = 0L
                            elapsedMs = 0L
                            laps = emptyList()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text(
                        text = if (running) "Круг" else "Сброс",
                        fontSize = 16.sp
                    )
                }

                Button(
                    onClick = {
                        if (running) {
                            accumulatedMs += SystemClock.elapsedRealtime() - startRealtime
                            elapsedMs = accumulatedMs
                            running = false
                        } else {
                            startRealtime = SystemClock.elapsedRealtime()
                            running = true
                        }
                    },
                    modifier = Modifier
                        .weight(1.3f)
                        .height(58.dp),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text(
                        text = if (running) "Пауза" else "Продолжить",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        if (laps.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (hasData) "Нажми «Круг», чтобы засечь отрезок" else "Круги появятся после старта",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                itemsIndexed(laps) { idx, lapTotal ->
                    val prevTotal = laps.getOrNull(idx + 1) ?: 0L
                    val lapDiff = lapTotal - prevTotal
                    val lapNumber = laps.size - idx

                    GlassCard(
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Круг $lapNumber",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = formatStopwatch(lapDiff),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Всего: ${formatStopwatch(lapTotal)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
