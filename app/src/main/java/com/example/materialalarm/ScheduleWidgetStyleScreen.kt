package com.example.materialalarm

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val BG_PRESETS = listOf(
    "Чёрный" to 0xFF000000.toInt(),
    "Тёмно-серый" to 0xFF1C1C1E.toInt(),
    "Тёмно-синий" to 0xFF0B1B33.toInt(),
    "Тёмно-фиолетовый" to 0xFF1B1035.toInt(),
    "Тёмно-зелёный" to 0xFF0B2B1B.toInt(),
    "Бордовый" to 0xFF2B0B12.toInt(),
    "Белый" to 0xFFFFFFFF.toInt()
)

private val TEXT_PRESETS = listOf(
    "Белый" to 0xFFFFFFFF.toInt(),
    "Светло-серый" to 0xFFD1D1D6.toInt(),
    "Чёрный" to 0xFF000000.toInt(),
    "Кремовый" to 0xFFF5E6C8.toInt()
)

private val ACCENT_PRESETS = listOf(
    "Красный" to 0xFFFF3B30.toInt(),
    "Оранжевый" to 0xFFFF9500.toInt(),
    "Жёлтый" to 0xFFFFCC00.toInt(),
    "Зелёный" to 0xFF34C759.toInt(),
    "Голубой" to 0xFF32ADE6.toInt(),
    "Синий" to 0xFF0A84FF.toInt(),
    "Фиолетовый" to 0xFFAF52DE.toInt(),
    "Розовый" to 0xFFFF2D55.toInt()
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ScheduleWidgetStyleScreen(onClose: () -> Unit) {
    val context = LocalContext.current
    var style by remember { mutableStateOf(ScheduleWidgetStyleStorage.load(context)) }

    var bgHex by remember { mutableStateOf(intToHex(style.backgroundColor)) }
    var textHex by remember { mutableStateOf(intToHex(style.textColor)) }
    var accentHex by remember { mutableStateOf(intToHex(style.accentColor)) }

    LaunchedEffect(style.backgroundColor) { bgHex = intToHex(style.backgroundColor) }
    LaunchedEffect(style.textColor) { textHex = intToHex(style.textColor) }
    LaunchedEffect(style.accentColor) { accentHex = intToHex(style.accentColor) }

    fun apply(newStyle: ScheduleWidgetStyle) {
        style = newStyle
        ScheduleWidgetStyleStorage.save(context, newStyle)
        ScheduleWidgetProvider.updateAll(context)
        ScheduleWidgetScheduler.scheduleNext(context)
    }

    val pickImage = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            apply(style.copy(imageUri = uri.toString()))
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Стиль виджета", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onClose) { Icon(Icons.Default.Close, null) }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            GlassCard(shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Фон виджета", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BG_PRESETS.forEach { (name, color) ->
                            FilterChip(
                                selected = style.backgroundColor == color,
                                onClick = { apply(style.copy(backgroundColor = color)) },
                                label = { Text(name, fontSize = 11.sp, maxLines = 1) },
                                leadingIcon = {
                                    Box(
                                        Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(Color(color))
                                    )
                                }
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = bgHex,
                            onValueChange = { bgHex = it },
                            label = { Text("HEX фона") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Button(onClick = {
                            apply(style.copy(backgroundColor = parseHexToInt(bgHex, style.backgroundColor)))
                        }) { Text("OK") }
                    }
                }
            }

            GlassCard(shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Картинка-фон", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Button(
                        onClick = { pickImage.launch(arrayOf("image/*")) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (style.imageUri.isBlank()) "Выбрать картинку" else "Сменить картинку")
                    }
                    if (style.imageUri.isNotBlank()) {
                        TextButton(
                            onClick = { apply(style.copy(imageUri = "")) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Убрать картинку", color = MaterialTheme.colorScheme.error)
                        }
                    }
                    Text("Затемнение картинки:", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0 to "Слабое", 1 to "Среднее", 2 to "Сильное").forEach { (lvl, name) ->
                            FilterChip(
                                selected = style.overlayLevel == lvl,
                                onClick = { apply(style.copy(overlayLevel = lvl)) },
                                label = { Text(name, fontSize = 11.sp) }
                            )
                        }
                    }
                }
            }

            GlassCard(shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Цвет текста", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TEXT_PRESETS.forEach { (name, color) ->
                            FilterChip(
                                selected = style.textColor == color,
                                onClick = { apply(style.copy(textColor = color)) },
                                label = { Text(name, fontSize = 11.sp, maxLines = 1) },
                                leadingIcon = {
                                    Box(
                                        Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(Color(color))
                                    )
                                }
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = textHex,
                            onValueChange = { textHex = it },
                            label = { Text("HEX текста") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Button(onClick = {
                            apply(style.copy(textColor = parseHexToInt(textHex, style.textColor)))
                        }) { Text("OK") }
                    }
                }
            }

            GlassCard(shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Акцентный цвет", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ACCENT_PRESETS.forEach { (name, color) ->
                            FilterChip(
                                selected = style.accentColor == color,
                                onClick = { apply(style.copy(accentColor = color)) },
                                label = { Text(name, fontSize = 11.sp, maxLines = 1) },
                                leadingIcon = {
                                    Box(
                                        Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(Color(color))
                                    )
                                }
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = accentHex,
                            onValueChange = { accentHex = it },
                            label = { Text("HEX акцента") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Button(onClick = {
                            apply(style.copy(accentColor = parseHexToInt(accentHex, style.accentColor)))
                        }) { Text("OK") }
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    ScheduleWidgetStyleStorage.reset(context)
                    val def = ScheduleWidgetStyleStorage.load(context)
                    apply(def)
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Сбросить стиль виджета")
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
