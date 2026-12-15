package com.example.materialalarm

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import java.lang.ref.WeakReference
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI

data class PaletteOption(val id: String, val name: String, val seed: Color)

val PALETTES = listOf(
    PaletteOption("violet", "Фиолетовый", Color(0xFF6750A4)),
    PaletteOption("ocean", "Океан", Color(0xFF00629E)),
    PaletteOption("forest", "Изумруд", Color(0xFF2E6C3B)),
    PaletteOption("sunset", "Закат", Color(0xFFB45309)),
    PaletteOption("rose", "Роза", Color(0xFFB3265A))
)

fun parseHexColor(input: String, fallback: Color): Color {
    val clean = input.trim().removePrefix("#")
    if (clean.length != 6) return fallback
    return try {
        Color(0xFF000000L or clean.toLong(16))
    } catch (_: Exception) {
        fallback
    }
}

fun schemeFromSeed(seed: Color, dark: Boolean): ColorScheme {
    val base = if (dark) darkColorScheme() else lightColorScheme()
    val primary = if (dark) lerp(Color.White, seed, 0.65f) else seed
    val onPrimary = if (dark) Color(0xFF1D192B) else Color.White
    val primaryContainer = if (dark) lerp(Color.Black, seed, 0.55f) else lerp(Color.White, seed, 0.18f)
    val onPrimaryContainer = if (dark) Color.White else lerp(Color.Black, seed, 0.85f)
    val secondary = if (dark) lerp(Color.White, seed, 0.45f) else lerp(Color.Black, seed, 0.75f)
    val secondaryContainer = if (dark) lerp(Color.Black, seed, 0.35f) else lerp(Color.White, seed, 0.25f)
    val onSecondaryContainer = if (dark) Color.White else Color(0xFF1D192B)

    return base.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = if (dark) lerp(Color.White, seed, 0.5f) else lerp(seed, Color(0xFFFFB870), 0.5f),
        surfaceTint = primary
    )
}

fun buildAlarmColorScheme(context: Context, settings: AppSettings, systemDark: Boolean): ColorScheme {
    val dark = when {
        settings.autoThemeByTime -> {
            val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
            hour < 7 || hour >= 20
        }
        settings.themeMode == 1 -> false
        settings.themeMode == 2 -> true
        else -> systemDark
    }
    val baseScheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && settings.useDynamicColor) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        val seed = if (settings.paletteId == "custom") {
            parseHexColor(settings.customHex, Color(0xFF6750A4))
        } else {
            PALETTES.firstOrNull { it.id == settings.paletteId }?.seed ?: Color(0xFF6750A4)
        }
        schemeFromSeed(seed, dark)
    }
    val amoled = if (dark && settings.pureBlack && !settings.liquidGlass) {
        baseScheme.copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceContainerLowest = Color.Black,
            surfaceContainerLow = Color(0xFF0A0A0C),
            surfaceContainer = Color(0xFF121214),
            surfaceContainerHigh = Color(0xFF1A1A1D),
            surfaceContainerHighest = Color(0xFF252528)
        )
    } else baseScheme

    if (settings.liquidGlass) {
        return if (dark) {
            amoled.copy(
                background = Color(0xFF060812),
                onBackground = Color.White,
                surface = Color.Transparent,
                onSurface = Color.White,
                surfaceVariant = Color.White.copy(alpha = 0.14f),
                onSurfaceVariant = Color.White.copy(alpha = 0.78f),
                surfaceContainer = Color.White.copy(alpha = 0.12f),
                surfaceContainerHigh = Color.White.copy(alpha = 0.18f),
                surfaceContainerHighest = Color.White.copy(alpha = 0.24f),
                outline = Color.White.copy(alpha = 0.35f)
            )
        } else {
            amoled.copy(
                background = Color(0xFFEEF2FF),
                onBackground = Color(0xFF0E1326),
                surface = Color.Transparent,
                onSurface = Color(0xFF0E1326),
                surfaceVariant = Color.White.copy(alpha = 0.45f),
                onSurfaceVariant = Color(0xFF2B3147),
                surfaceContainer = Color.White.copy(alpha = 0.45f),
                surfaceContainerHigh = Color.White.copy(alpha = 0.58f),
                surfaceContainerHighest = Color.White.copy(alpha = 0.70f),
                outline = Color.Black.copy(alpha = 0.18f)
            )
        }
    }
    return amoled
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialAlarmApp()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MaterialAlarmApp() {
    Box(modifier = Modifier.fillMaxSize()) {

    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    var settings by remember { mutableStateOf(AppSettingsStorage.load(context)) }
    val colorScheme = remember(settings, systemDark) {
        buildAlarmColorScheme(context, settings, systemDark)
    }
    val isDark = colorScheme.onSurface.luminance() > 0.5f

    val glassTransition = rememberInfiniteTransition(label = "glass")
    val sheenPhase by glassTransition.animateFloat(
        initialValue = -0.4f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sheen"
    )
    val bgPhase by glassTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bgPhase"
    )

    val hasCustomBg = settings.liquidGlass || settings.wallpaperType != "default"

    fun updateSettings(newSettings: AppSettings) {
        settings = newSettings
        AppSettingsStorage.save(context, newSettings)
    }

    val notifPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        LessonNotifier.scheduleAll(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    var selectedTab by remember { mutableStateOf(0) }
    var alarms by remember { mutableStateOf(AlarmStorage.load(context)) }
    var worldClocks by remember { mutableStateOf(WorldClockStorage.load(context)) }
    var showDialog by remember { mutableStateOf(false) }
    var editingAlarm by remember { mutableStateOf<AlarmItem?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var showTracker by remember { mutableStateOf(false) }
    var showScheduleEditor by remember { mutableStateOf(false) }
    var showWidgetStyle by remember { mutableStateOf(false) }
    var showAddClockDialog by remember { mutableStateOf(false) }

    fun updateAlarms(newList: List<AlarmItem>) {
        alarms = newList
        AlarmStorage.save(context, newList)
        newList.forEach { AlarmScheduler.schedule(context, it) }
        WidgetUpdater.updateAll(context)
    }

    fun updateWorldClocks(newList: List<WorldClockItem>) {
        worldClocks = newList
        WorldClockStorage.save(context, newList)
    }

    CompositionLocalProvider(
        LocalLiquidGlass provides settings.liquidGlass,
        LocalGlassSheenPhase provides if (settings.liquidGlass) sheenPhase else 0f,
        LocalGlassAlpha provides settings.glassAlpha
    ) {
        MaterialTheme(colorScheme = colorScheme) {
            Box(modifier = Modifier.fillMaxSize()) {
                AppBackground(settings = settings, phase = bgPhase, sheenPhase = sheenPhase)

                if (showWidgetStyle) {
                    BackHandler { showWidgetStyle = false }
                    ScheduleWidgetStyleScreen(onClose = { showWidgetStyle = false })
                } else if (showScheduleEditor) {
                    BackHandler { showScheduleEditor = false }
                    ScheduleEditorScreen(onClose = { showScheduleEditor = false })
                } else if (showTracker) {
                    BackHandler { showTracker = false }
                    TrackerScreen(onClose = { showTracker = false })
                } else if (showSettings) {
                    BackHandler { showSettings = false }
                    SettingsScreen(
                        settings = settings,
                        onSettingsChange = { updateSettings(it) },
                        onClose = { showSettings = false },
                        onOpenTracker = { showTracker = true },
                        onOpenScheduleEditor = { showScheduleEditor = true },
                        onOpenWidgetStyle = { showWidgetStyle = true }
                    )
                } else {
                    Scaffold(
                        containerColor = if (hasCustomBg) Color.Transparent else MaterialTheme.colorScheme.background,
                        topBar = {
                            CenterAlignedTopAppBar(
                                title = {
                                    Text(
                                        when (selectedTab) {
                                            0 -> "Мой будильник"
                                            1 -> "Мировые часы"
                                            2 -> "Таймер"
                                            else -> "Секундомер"
                                        },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 22.sp
                                    )
                                },
                                actions = {
                                    IconButton(onClick = { showSettings = true }) {
                                        Icon(Icons.Default.Settings, contentDescription = "Настройки")
                                    }
                                },
                                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                    containerColor = if (hasCustomBg) Color.Transparent else MaterialTheme.colorScheme.background
                                )
                            )
                        },
                        bottomBar = {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .padding(horizontal = 20.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                val capsuleMod = if (settings.liquidGlass) {
                                    Modifier.liquidGlassSurface(
                                        active = true,
                                        shape = RoundedCornerShape(36.dp),
                                        tint = MaterialTheme.colorScheme.surfaceContainerHigh
                                    )
                                } else {
                                    Modifier.background(
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        shape = RoundedCornerShape(36.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(capsuleMod)
                                        .padding(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CapsuleNavItem(
                                            selected = selectedTab == 0,
                                            icon = Icons.Default.Notifications,
                                            label = "Будильник",
                                            onClick = { selectedTab = 0 },
                                            modifier = Modifier.weight(1f)
                                        )
                                        CapsuleNavItem(
                                            selected = selectedTab == 1,
                                            icon = Icons.Default.Place,
                                            label = "Часы",
                                            onClick = { selectedTab = 1 },
                                            modifier = Modifier.weight(1f)
                                        )
                                        CapsuleNavItem(
                                            selected = selectedTab == 2,
                                            icon = Icons.Default.PlayArrow,
                                            label = "Таймер",
                                            onClick = { selectedTab = 2 },
                                            modifier = Modifier.weight(1f)
                                        )
                                        CapsuleNavItem(
                                            selected = selectedTab == 3,
                                            icon = Icons.Default.Refresh,
                                            label = "Секундомер",
                                            onClick = { selectedTab = 3 },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        },
                        floatingActionButton = {
                            if (selectedTab <= 1) {
                                val onFabClick: () -> Unit = {
                                    if (selectedTab == 0) {
                                        editingAlarm = null
                                        showDialog = true
                                    } else {
                                        showAddClockDialog = true
                                    }
                                }
                                if (settings.liquidGlass) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .liquidGlassSurface(
                                                active = true,
                                                shape = RoundedCornerShape(20.dp),
                                                tint = MaterialTheme.colorScheme.primaryContainer
                                            )
                                            .clickable(onClick = onFabClick),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.Add,
                                            contentDescription = "Добавить",
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                } else {
                                    FloatingActionButton(
                                        onClick = onFabClick,
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        shape = RoundedCornerShape(20.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "Добавить")
                                    }
                                }
                            }
                        }
                    ) { padding ->
                        when (selectedTab) {
                            0 -> {
                                if (alarms.isEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(padding),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("Пока пусто", style = MaterialTheme.typography.headlineSmall)
                                            Spacer(Modifier.height(8.dp))
                                            Text(
                                                "Нажми +, чтобы добавить первый будильник",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                } else {
                                    LazyColumn(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(padding)
                                            .padding(horizontal = 16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                        contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp)
                                    ) {
                                        items(alarms, key = { it.id }) { alarm ->
                                            AlarmCard(
                                                alarm = alarm,
                                                onClick = {
                                                    editingAlarm = alarm
                                                    showDialog = true
                                                },
                                                onToggle = { enabled ->
                                                    updateAlarms(
                                                        alarms.map {
                                                            if (it.id == alarm.id) it.copy(enabled = enabled) else it
                                                        }
                                                    )
                                                },
                                                onDelete = {
                                                    AlarmScheduler.cancel(context, alarm)
                                                    updateAlarms(alarms.filterNot { it.id == alarm.id })
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            1 -> {
                                ClockScreen(
                                    worldClocks = worldClocks,
                                    settings = settings,
                                    onDelete = { item ->
                                        updateWorldClocks(worldClocks.filterNot { it.id == item.id })
                                    },
                                    modifier = Modifier.padding(padding)
                                )
                            }
                            2 -> {
                                TimerScreen(modifier = Modifier.padding(padding))
                            }
                            else -> {
                                StopwatchScreen(modifier = Modifier.padding(padding))
                            }
                        }
                    }

                    if (showDialog) {
                        AddAlarmDialog(
                            initialAlarm = editingAlarm,
                            settings = settings,
                            onDismiss = {
                                showDialog = false
                                editingAlarm = null
                            },
                            onSave = { item ->
                                val existing = alarms.firstOrNull { it.id == item.id }
                                val newList = if (existing != null) {
                                    AlarmScheduler.cancel(context, existing)
                                    alarms.map { if (it.id == item.id) item else it }
                                } else {
                                    alarms + item
                                }
                                updateAlarms(newList)
                                showDialog = false
                                editingAlarm = null
                            }
                        )
                    }

                    if (showAddClockDialog) {
                        AddWorldClockDialog(
                            existing = worldClocks,
                            onDismiss = { showAddClockDialog = false },
                            onAdd = { preset ->
                                if (worldClocks.none { it.zoneId == preset.zoneId }) {
                                    val newItem = WorldClockItem(
                                        id = (System.currentTimeMillis() % Int.MAX_VALUE).toInt(),
                                        zoneId = preset.zoneId,
                                        label = preset.label
                                    )
                                    updateWorldClocks(worldClocks + newItem)
                                }
                                showAddClockDialog = false
                            }
                        )
                    }
                }
            }
        }
    }

        if (settings.mascotEnabled && !showSettings && !showTracker) {
            MascotOverlay(
                count = settings.mascotCount,
                mascotUri = settings.mascotUri,
                speedLevel = settings.mascotSpeed,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (settings.snowEnabled) {
            SnowOverlay(
                intensity = settings.snowIntensity,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun CapsuleNavItem(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isGlass = LocalLiquidGlass.current
    val bgColor by animateColorAsState(
        targetValue = when {
            selected && isGlass -> Color.White.copy(alpha = 0.22f)
            selected -> MaterialTheme.colorScheme.primaryContainer
            else -> Color.Transparent
        },
        animationSpec = tween(250),
        label = "capsuleBg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(250),
        label = "capsuleContent"
    )
    Box(
        modifier = modifier
            .height(46.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(bgColor)
            .then(
                if (isGlass && selected) {
                    Modifier.border(
                        1.dp,
                        Color.White.copy(alpha = 0.45f),
                        RoundedCornerShape(28.dp)
                    )
                } else Modifier
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = contentColor, modifier = Modifier.size(22.dp))
            if (selected) {
                Spacer(Modifier.width(6.dp))
                Text(label, color = contentColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmCard(
    alarm: AlarmItem,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    GlassCard(
        onClick = onClick,
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (alarm.enabled)
                MaterialTheme.colorScheme.surfaceContainerHigh
            else
                MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = String.format(Locale.getDefault(), "%02d:%02d", alarm.hour, alarm.minute),
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (alarm.enabled)
                        MaterialTheme.colorScheme.onSurface
                    else
                        MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = buildString {
                        append(alarm.label)
                        append(" • ")
                        if (alarm.daysMask == 0) append("Ежедневно")
                        else append(daysText(alarm.daysMask))
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = buildString {
                        append("Звук: ${alarm.soundTitle} • Отложить: ${alarm.snoozeMinutes} мин")
                        if (alarm.skipWeekends) append(" • без вых.")
                        if (alarm.skipHolidays) append(" • без праздн.")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Удалить",
                    tint = MaterialTheme.colorScheme.error
                )
            }
            Switch(
                checked = alarm.enabled,
                onCheckedChange = onToggle
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddAlarmDialog(
    initialAlarm: AlarmItem?,
    settings: AppSettings,
    onDismiss: () -> Unit,
    onSave: (AlarmItem) -> Unit
) {
    val context = LocalContext.current
    val isGlass = LocalLiquidGlass.current
    val state = rememberTimePickerState(
        initialHour = initialAlarm?.hour ?: 7,
        initialMinute = initialAlarm?.minute ?: 0,
        is24Hour = true
    )
    var label by remember { mutableStateOf(initialAlarm?.label ?: "Будильник") }
    var daysMask by remember { mutableStateOf(initialAlarm?.daysMask ?: 0) }
    var soundUri by remember { mutableStateOf(initialAlarm?.soundUri ?: "") }
    var soundTitle by remember { mutableStateOf(initialAlarm?.soundTitle ?: "Системный будильник") }
    var snoozeMinutes by remember { mutableStateOf(initialAlarm?.snoozeMinutes ?: settings.defaultSnooze) }
    var vibrate by remember { mutableStateOf(initialAlarm?.vibrate ?: settings.defaultVibrate) }
    var fadeIn by remember { mutableStateOf(initialAlarm?.fadeIn ?: settings.defaultFadeIn) }
    var skipWeekends by remember { mutableStateOf(initialAlarm?.skipWeekends ?: settings.defaultSkipWeekends) }
    var skipHolidays by remember { mutableStateOf(initialAlarm?.skipHolidays ?: settings.defaultSkipHolidays) }
    var showSoundPicker by remember { mutableStateOf(false) }

    val dayNames = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")

    val audioPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            soundUri = uri.toString()
            soundTitle = "Мой MP3"
        }
    }

    val systemRingtonePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val data = res.data
            val uri: Uri? = if (Build.VERSION.SDK_INT >= 33) {
                data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            if (uri == null) {
                soundUri = "silent"
                soundTitle = "Только вибрация"
            } else {
                val title = RingtoneManager.getRingtone(context, uri)?.getTitle(context) ?: "Свой звук"
                soundUri = uri.toString()
                soundTitle = title
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            tonalElevation = if (isGlass) 0.dp else 6.dp,
            color = if (isGlass) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth()
                .then(
                    if (isGlass) {
                        Modifier.liquidGlassSurface(
                            active = true,
                            shape = RoundedCornerShape(32.dp),
                            tint = MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                    } else Modifier
                )
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    if (initialAlarm == null) "Новый будильник" else "Изменить будильник",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(8.dp))
                TimePicker(state = state)
                Spacer(Modifier.height(8.dp))

                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                    dayNames.forEachIndexed { index, day ->
                        val selected = (daysMask and (1 shl index)) != 0
                        FilterChip(
                            selected = selected,
                            onClick = {
                                daysMask = if (selected) {
                                    daysMask and (1 shl index).inv()
                                } else {
                                    daysMask or (1 shl index)
                                }
                            },
                            label = { Text(day, fontSize = 12.sp) }
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Название") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(8.dp))

                OutlinedButton(
                    onClick = { showSoundPicker = true },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Мелодия: $soundTitle", maxLines = 1)
                }

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Вибрация", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = vibrate, onCheckedChange = { vibrate = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Плавная громкость", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = fadeIn, onCheckedChange = { fadeIn = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Не будить по выходным", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = skipWeekends, onCheckedChange = { skipWeekends = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Пропускать праздники РФ", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = skipHolidays, onCheckedChange = { skipHolidays = it })
                }

                Spacer(Modifier.height(4.dp))
                Text("Отложить на:", style = MaterialTheme.typography.bodySmall)
                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                    listOf(5, 10, 15).forEach { m ->
                        FilterChip(
                            selected = snoozeMinutes == m,
                            onClick = { snoozeMinutes = m },
                            label = { Text("$m мин") }
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Отмена") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val id = initialAlarm?.id ?: (System.currentTimeMillis() % Int.MAX_VALUE).toInt()
                            onSave(
                                AlarmItem(
                                    id = id,
                                    hour = state.hour,
                                    minute = state.minute,
                                    enabled = initialAlarm?.enabled ?: true,
                                    daysMask = daysMask,
                                    label = label.ifBlank { "Будильник" },
                                    soundUri = soundUri,
                                    soundTitle = soundTitle,
                                    snoozeMinutes = snoozeMinutes,
                                    vibrate = vibrate,
                                    fadeIn = fadeIn,
                                    skipWeekends = skipWeekends,
                                    skipHolidays = skipHolidays
                                )
                            )
                        },
                        shape = RoundedCornerShape(16.dp)
                    ) { Text("Сохранить") }
                }
            }
        }
    }

    if (showSoundPicker) {
        Dialog(onDismissRequest = { showSoundPicker = false }) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = if (isGlass) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.then(
                    if (isGlass) {
                        Modifier.liquidGlassSurface(
                            active = true,
                            shape = RoundedCornerShape(28.dp),
                            tint = MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                    } else Modifier
                )
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("Выбор мелодии", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(12.dp))
                    TextButton(
                        onClick = {
                            soundUri = ""
                            soundTitle = "Системный будильник"
                            showSoundPicker = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Системный будильник") }
                    TextButton(
                        onClick = {
                            soundUri = "synth"
                            soundTitle = "Встроенная мелодия"
                            showSoundPicker = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Встроенная мелодия (синтез)") }
                    TextButton(
                        onClick = {
                            soundUri = "silent"
                            soundTitle = "Только вибрация"
                            showSoundPicker = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Только вибрация") }
                    TextButton(
                        onClick = {
                            showSoundPicker = false
                            val existing = if (soundUri.startsWith("content://")) Uri.parse(soundUri) else null
                            val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                                putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Мелодия будильника")
                                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)
                                putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existing)
                            }
                            try {
                                systemRingtonePicker.launch(intent)
                            } catch (_: Exception) {}
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Выбрать из звуков телефона...") }
                    TextButton(
                        onClick = {
                            showSoundPicker = false
                            audioPicker.launch(arrayOf("audio/*"))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Выбрать MP3 из памяти...") }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onSettingsChange: (AppSettings) -> Unit,
    onClose: () -> Unit,
    onOpenTracker: () -> Unit = {},
    onOpenScheduleEditor: () -> Unit = {},
    onOpenWidgetStyle: () -> Unit = {}
) {
    val context = LocalContext.current
    val isGlass = settings.liquidGlass
    val transparentBg = settings.liquidGlass || settings.wallpaperType != "default"
    var customHexInput by remember { mutableStateOf(settings.customHex) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use {
                    it.write(BackupManager.export(context).toByteArray())
                }
                Toast.makeText(context, "Настройки экспортированы", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val text = context.contentResolver.openInputStream(uri)
                    ?.bufferedReader()?.use { it.readText() } ?: ""
                BackupManager.import(context, text)
                Toast.makeText(context, "Импортировано, перезапуск...", Toast.LENGTH_SHORT).show()
                (context as? android.app.Activity)?.recreate()
            }
        }
    }

    val pickWallpaper = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onSettingsChange(settings.copy(wallpaperType = "static", wallpaperUri = uri.toString()))
        }
    }

    val pickMascot = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onSettingsChange(settings.copy(mascotUri = uri.toString(), mascotEnabled = true))
        }
    }

    Scaffold(
        containerColor = if (transparentBg) Color.Transparent else MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Оформление и звук", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = "Закрыть")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = if (transparentBg) Color.Transparent else MaterialTheme.colorScheme.background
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
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Трекер будильника", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Статистика пробуждений, отложенных звонков и история событий",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onOpenTracker,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Открыть трекер")
                    }
                }
            }

            GlassCard(shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Расписание уроков", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Редактирование уроков, времени и эмодзи", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(
                        onClick = onOpenScheduleEditor,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Редактировать расписание")
                    }
                    OutlinedButton(
                        onClick = onOpenWidgetStyle,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Стиль виджета (цвета и фон)")
                    }
                }
            }

            GlassCard(shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Виджеты на рабочий стол", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Добавить можно через системное окно закрепления виджета",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                        Button(
                            onClick = { WidgetUpdater.requestPinWidget(context, ClockWidgetProvider::class.java) },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Часы 2×2", maxLines = 1)
                        }
                        Button(
                            onClick = { WidgetUpdater.requestPinWidget(context, AlarmWidgetProvider::class.java) },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Будильник 4×2", maxLines = 1)
                        }
                    }
                        Button(
                            onClick = { WidgetUpdater.requestPinWidget(context, ScheduleWidgetProvider::class.java) },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Расписание 4×4", maxLines = 1)
                        }
                }
            }

            GlassCard(shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Резервная копия", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Button(
                        onClick = { exportLauncher.launch("alarm_backup.json") },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Экспорт настроек") }
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("application/json")) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Импорт настроек") }
                }
            }

            GlassCard(shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Уведомления о начале уроков", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text("Напоминание перед звонком", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = settings.lessonNotifications,
                            onCheckedChange = {
                                onSettingsChange(settings.copy(lessonNotifications = it))
                                LessonNotifier.scheduleAll(context)
                            }
                        )
                    }
                    if (settings.lessonNotifications) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5, 10, 15).forEach { m ->
                                FilterChip(
                                    selected = settings.lessonNotifyMinutes == m,
                                    onClick = {
                                        onSettingsChange(settings.copy(lessonNotifyMinutes = m))
                                        LessonNotifier.scheduleAll(context)
                                    },
                                    label = { Text("$m мин", fontSize = 11.sp) }
                                )
                            }
                        }
                    }
                }
            }

            GlassCard(shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Стиль интерфейса", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                        FilterChip(
                            selected = !settings.liquidGlass,
                            onClick = { onSettingsChange(settings.copy(liquidGlass = false)) },
                            label = { Text("Material 3") }
                        )
                        FilterChip(
                            selected = settings.liquidGlass,
                            onClick = { onSettingsChange(settings.copy(liquidGlass = true)) },
                            label = { Text("Liquid Glass") }
                        )
                    }
                    if (settings.liquidGlass) {
                        Text("Прозрачность стекла:", style = MaterialTheme.typography.bodySmall)
                        FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                            listOf(0 to "Лёгкая", 1 to "Средняя", 2 to "Сильная").forEach { (i, name) ->
                                FilterChip(selected = settings.glassAlpha == i, onClick = { onSettingsChange(settings.copy(glassAlpha = i)) }, label = { Text(name, fontSize = 11.sp, maxLines = 1) })
                            }
                        }
                    }
                }
            }

            GlassCard(shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Обои приложения", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                        FilterChip(
                            selected = settings.wallpaperType == "default",
                            onClick = { onSettingsChange(settings.copy(wallpaperType = "default")) },
                            label = { Text("Стандарт", fontSize = 11.sp, maxLines = 1) }
                        )
                        FilterChip(
                            selected = settings.wallpaperType == "live",
                            onClick = { onSettingsChange(settings.copy(wallpaperType = "live")) },
                            label = { Text("Живые", fontSize = 11.sp, maxLines = 1) }
                        )
                        FilterChip(
                            selected = settings.wallpaperType == "static",
                            onClick = {
                                if (settings.wallpaperUri.isNotBlank()) {
                                    onSettingsChange(settings.copy(wallpaperType = "static"))
                                } else {
                                    pickWallpaper.launch(arrayOf("image/*"))
                                }
                            },
                            label = { Text("Картинка", fontSize = 11.sp, maxLines = 1) }
                        )
                    }

                    if (settings.wallpaperType == "live") {
                        Text("Стиль живых обоев (7):", style = MaterialTheme.typography.bodySmall)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                0 to "Аврора",
                                1 to "Океан",
                                2 to "Космос",
                                3 to "Закат",
                                4 to "Матрица",
                                5 to "Минимал",
                                6 to "Сияние"
                            ).forEach { (style, name) ->
                                FilterChip(
                                    selected = settings.liveWallpaperStyle == style,
                                    onClick = { onSettingsChange(settings.copy(liveWallpaperStyle = style)) },
                                    label = { Text(name, fontSize = 11.sp, maxLines = 1) }
                                )
                            }
                        }
                    }

                    if (settings.wallpaperType == "static") {
                        OutlinedButton(
                            onClick = { pickWallpaper.launch(arrayOf("image/*")) },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (settings.wallpaperUri.isBlank()) "Выбрать картинку из галереи" else "Сменить картинку")
                        }
                        if (settings.wallpaperUri.isNotBlank()) {
                            TextButton(
                                onClick = { onSettingsChange(settings.copy(wallpaperUri = "", wallpaperType = "default")) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Убрать картинку", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            GlassCard(shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Питомцы на панели", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text("Бегают по линии, можно поднимать и ронять", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = settings.mascotEnabled,
                            onCheckedChange = { onSettingsChange(settings.copy(mascotEnabled = it)) }
                        )
                    }

                    if (settings.mascotEnabled) {
                        FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                            listOf(1, 2, 3, 4).forEach { c ->
                                FilterChip(
                                    selected = settings.mascotCount == c,
                                    onClick = { onSettingsChange(settings.copy(mascotCount = c)) },
                                    label = { Text("$c шт.", fontSize = 12.sp) }
                                )
                            }
                        }

                        FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                            listOf(0 to "Медленно", 1 to "Обычно", 2 to "Быстро").forEach { (sp, name) ->
                                FilterChip(
                                    selected = settings.mascotSpeed == sp,
                                    onClick = { onSettingsChange(settings.copy(mascotSpeed = sp)) },
                                    label = { Text(name, fontSize = 12.sp) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { pickMascot.launch(arrayOf("image/*")) },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (settings.mascotUri.isBlank()) "Своя картинка" else "Сменить картинку", fontSize = 12.sp)
                            }
                            if (settings.mascotUri.isNotBlank()) {
                                TextButton(
                                    onClick = { onSettingsChange(settings.copy(mascotUri = "")) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Сбросить", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }

            GlassCard(shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Снегопад во всём приложении", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text("Анимация снега поверх интерфейса", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = settings.snowEnabled,
                            onCheckedChange = { onSettingsChange(settings.copy(snowEnabled = it)) }
                        )
                    }
                    if (settings.snowEnabled) {
                        FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                            listOf(0 to "Легкий", 1 to "Средний", 2 to "Сильный").forEach { (i, name) ->
                                FilterChip(
                                    selected = settings.snowIntensity == i,
                                    onClick = { onSettingsChange(settings.copy(snowIntensity = i)) },
                                    label = { Text(name, fontSize = 11.sp, maxLines = 1) }
                                )
                            }
                        }
                        Text("Скорость:", style = MaterialTheme.typography.bodySmall)
                        FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                            listOf(0 to "Медленно", 1 to "Обычно", 2 to "Быстро").forEach { (i, name) ->
                                FilterChip(selected = settings.snowSpeed == i, onClick = { onSettingsChange(settings.copy(snowSpeed = i)) }, label = { Text(name, fontSize = 11.sp, maxLines = 1) })
                            }
                        }
                        Text("Размер снежинок:", style = MaterialTheme.typography.bodySmall)
                        FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                            listOf(0 to "Мелкий", 1 to "Средний", 2 to "Крупный").forEach { (i, name) ->
                                FilterChip(selected = settings.snowSize == i, onClick = { onSettingsChange(settings.copy(snowSize = i)) }, label = { Text(name, fontSize = 11.sp, maxLines = 1) })
                            }
                        }
                    }
                }
            }

            GlassCard(shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Тема", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                        listOf(0 to "Система", 1 to "Светлая", 2 to "Тёмная").forEach { (mode, name) ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { onSettingsChange(settings.copy(themeMode = mode)) },
                                label = { Text(name, fontSize = 11.sp, maxLines = 1) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Авто-тема по времени", modifier = Modifier.weight(1f))
                        Switch(
                            checked = settings.autoThemeByTime,
                            onCheckedChange = { onSettingsChange(settings.copy(autoThemeByTime = it)) }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Material You (динамические цвета)")
                            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                                Text(
                                    "Доступно только на Android 12+",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        Switch(
                            checked = settings.useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                            enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                            onCheckedChange = {
                                onSettingsChange(settings.copy(useDynamicColor = it))
                            }
                        )
                    }
                }
            }

            GlassCard(shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Иконка приложения", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                        listOf(
                            "default" to "Классика",
                            "minimal" to "Минимал",
                            "neon" to "Неон",
                            "dark" to "Тёмная",
                            "ocean" to "Океан",
                            "sunset" to "Закат"
                        ).forEach { (id, name) ->
                            FilterChip(
                                selected = settings.appIcon == id,
                                onClick = {
                                    onSettingsChange(settings.copy(appIcon = id))
                                    AppIconManager.applyIcon(context, id)
                                },
                                label = { Text(name, fontSize = 11.sp, maxLines = 1) }
                            )
                        }
                    }
                }
            }

            GlassCard(shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Цветовая палитра", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Работает, когда Material You выключен",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        PALETTES.forEach { p ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(p.seed)
                                        .border(
                                            width = if (settings.paletteId == p.id) 3.dp else 1.dp,
                                            color = if (settings.paletteId == p.id)
                                                MaterialTheme.colorScheme.onSurface
                                            else
                                                MaterialTheme.colorScheme.outline,
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            onSettingsChange(settings.copy(paletteId = p.id))
                                        }
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(p.name, fontSize = 10.sp)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = customHexInput,
                        onValueChange = { customHexInput = it },
                        label = { Text("Свой цвет (HEX, например #00BCD4)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val normalized = if (customHexInput.startsWith("#")) customHexInput else "#$customHexInput"
                            onSettingsChange(
                                settings.copy(
                                    paletteId = "custom",
                                    customHex = normalized,
                                    useDynamicColor = false
                                )
                            )
                        },
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Применить свой цвет")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Чистый чёрный фон (AMOLED)", modifier = Modifier.weight(1f))
                        Switch(
                            checked = settings.pureBlack,
                            onCheckedChange = { onSettingsChange(settings.copy(pureBlack = it)) }
                        )
                    }
                }
            }

            GlassCard(shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Часы и шрифт", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Шрифт цифр:", style = MaterialTheme.typography.bodySmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            0 to "Sans",
                            1 to "Mono",
                            2 to "Serif",
                            3 to "Рукоп.",
                            4 to "Тонк.",
                            5 to "Жирн.",
                            6 to "Флип"
                        ).forEach { (st, name) ->
                            FilterChip(
                                selected = settings.clockFontStyle == st,
                                onClick = { onSettingsChange(settings.copy(clockFontStyle = st)) },
                                label = { Text(name, fontSize = 11.sp, maxLines = 1) }
                            )
                        }
                    }
                    Text("Размер часов:", style = MaterialTheme.typography.bodySmall)
                    FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                        listOf(0 to "Мелкий", 1 to "Средний", 2 to "Крупный").forEach { (i, name) ->
                            FilterChip(selected = settings.clockFontSize == i, onClick = { onSettingsChange(settings.copy(clockFontSize = i)) }, label = { Text(name, fontSize = 11.sp, maxLines = 1) })
                        }
                    }
                    Text("Скругление карточек:", style = MaterialTheme.typography.bodySmall)
                    FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                        listOf(16, 20, 24, 28, 32).forEach { r ->
                            FilterChip(selected = settings.cornerRadius == r, onClick = { onSettingsChange(settings.copy(cornerRadius = r)) }, label = { Text("${r}dp", fontSize = 11.sp) })
                        }
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("24-часовой формат", modifier = Modifier.weight(1f)); Switch(settings.use24Hour, { onSettingsChange(settings.copy(use24Hour = it)) })
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Показывать секунды", modifier = Modifier.weight(1f)); Switch(settings.showSeconds, { onSettingsChange(settings.copy(showSeconds = it)) })
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Показывать дату", modifier = Modifier.weight(1f)); Switch(settings.showDate, { onSettingsChange(settings.copy(showDate = it)) })
                    }
                }
            }

            GlassCard(shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Аналоговые часы", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Показывать на вкладке «Часы»", modifier = Modifier.weight(1f))
                        Switch(
                            checked = settings.showAnalogLocal,
                            onCheckedChange = { onSettingsChange(settings.copy(showAnalogLocal = it)) }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Показывать у мировых городов", modifier = Modifier.weight(1f))
                        Switch(
                            checked = settings.showAnalogWorld,
                            onCheckedChange = { onSettingsChange(settings.copy(showAnalogWorld = it)) }
                        )
                    }

                    Text("Стиль циферблата:", style = MaterialTheme.typography.bodySmall)
                    FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                        listOf(0 to "Material", 1 to "Минимал", 2 to "Неон", 3 to "Жирный", 4 to "Тонкий").forEach { (style, name) ->
                            FilterChip(
                                selected = settings.analogStyle == style,
                                onClick = { onSettingsChange(settings.copy(analogStyle = style)) },
                                label = { Text(name, fontSize = 11.sp, maxLines = 1) }
                            )
                        }
                    }
                }
            }

            GlassCard(shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Звук по умолчанию", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Пауза «Отложить» для новых будильников:", style = MaterialTheme.typography.bodySmall)
                    FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                        listOf(5, 10, 15).forEach { m ->
                            FilterChip(
                                selected = settings.defaultSnooze == m,
                                onClick = { onSettingsChange(settings.copy(defaultSnooze = m)) },
                                label = { Text("$m мин") }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Вибрация", modifier = Modifier.weight(1f))
                        Switch(
                            checked = settings.defaultVibrate,
                            onCheckedChange = { onSettingsChange(settings.copy(defaultVibrate = it)) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Плавное нарастание громкости", modifier = Modifier.weight(1f))
                        Switch(
                            checked = settings.defaultFadeIn,
                            onCheckedChange = { onSettingsChange(settings.copy(defaultFadeIn = it)) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Пропускать выходные по умолчанию", modifier = Modifier.weight(1f))
                        Switch(
                            checked = settings.defaultSkipWeekends,
                            onCheckedChange = { onSettingsChange(settings.copy(defaultSkipWeekends = it)) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Пропускать праздники РФ по умолчанию", modifier = Modifier.weight(1f))
                        Switch(
                            checked = settings.defaultSkipHolidays,
                            onCheckedChange = { onSettingsChange(settings.copy(defaultSkipHolidays = it)) }
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun RingActivityScreen(
    hour: Int,
    minute: Int,
    label: String,
    snoozeMinutes: Int,
    isTimer: Boolean,
    colorScheme: ColorScheme,
    settings: AppSettings,
    weatherLine: String? = null,
    onStop: () -> Unit,
    onSnooze: () -> Unit
) {
    val liquidGlass = settings.liquidGlass
    val now = remember { Calendar.getInstance() }
    val currentHour = if (hour < 0) now.get(Calendar.HOUR_OF_DAY) else hour
    val currentMinute = if (minute < 0) now.get(Calendar.MINUTE) else minute
    val bgPhase by rememberInfiniteTransition(label = "ringBg").animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(18000, easing = LinearEasing)),
        label = "ringBgPhase"
    )

    CompositionLocalProvider(
        LocalLiquidGlass provides liquidGlass,
        LocalGlassSheenPhase provides 0.6f
    ) {
        MaterialTheme(colorScheme = colorScheme) {
            Box(modifier = Modifier.fillMaxSize()) {
                AppBackground(settings = settings, phase = bgPhase, sheenPhase = 0.6f)
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = if (liquidGlass) Color.Transparent else MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Spacer(Modifier.height(24.dp))

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(16.dp))
                            Text(
                                text = if (isTimer) "00:00" else String.format(Locale.getDefault(), "%02d:%02d", currentHour, currentMinute),
                                fontSize = 80.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = if (isTimer) "Время вышло!" else "Пора вставать!",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = onSnooze,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(60.dp),
                                shape = RoundedCornerShape(24.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            ) {
                                Text(
                                    if (isTimer) "Повторить 1 мин" else "Отложить на $snoozeMinutes минут",
                                    fontSize = 18.sp
                                )
                            }
                            Button(
                                onClick = onStop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(60.dp),
                                shape = RoundedCornerShape(24.dp)
                            ) {
                                Text("Выключить", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                if (settings.snowEnabled) {
                    SnowOverlay(
                        intensity = settings.snowIntensity,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

class RingActivity : ComponentActivity() {

    companion object {
        private var current: WeakReference<RingActivity>? = null
        fun finishIfOpen() {
            current?.get()?.finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        current = WeakReference(this)
        enableEdgeToEdge()

        val hour = intent.getIntExtra("hour", -1)
        val minute = intent.getIntExtra("minute", -1)
        val label = intent.getStringExtra("label") ?: "Будильник"
        val id = intent.getIntExtra("id", 0)
        val daysMask = intent.getIntExtra("daysMask", 0)
        val soundUri = intent.getStringExtra("soundUri") ?: ""
        val soundTitle = intent.getStringExtra("soundTitle") ?: "Системный будильник"
        val snoozeMinutes = intent.getIntExtra("snoozeMinutes", 5)
        val vibrate = intent.getBooleanExtra("vibrate", true)
        val fadeIn = intent.getBooleanExtra("fadeIn", true)
        val isTimer = intent.getBooleanExtra("isTimer", false)

        val settings = AppSettingsStorage.load(this)
        val uiMode = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val systemDark = uiMode == Configuration.UI_MODE_NIGHT_YES
        val scheme = buildAlarmColorScheme(this, settings, systemDark)

        setContent {
            RingActivityScreen(
                hour = hour,
                minute = minute,
                label = label,
                snoozeMinutes = snoozeMinutes,
                isTimer = isTimer,
                colorScheme = scheme,
                weatherLine = WeatherCache.line(this),
                settings = settings,
                onStop = {
                    AlarmSoundController.stop(this)
                    sendStopBroadcast(id, hour, minute, daysMask, label, soundUri, soundTitle, snoozeMinutes, vibrate, fadeIn, isTimer)
                    finish()
                },
                onSnooze = {
                    AlarmSoundController.stop(this)
                    sendSnoozeBroadcast(id, hour, minute, daysMask, label, soundUri, soundTitle, snoozeMinutes, vibrate, fadeIn, isTimer)
                    finish()
                }
            )
        }
    }

    private fun sendStopBroadcast(
        id: Int, hour: Int, minute: Int, mask: Int, label: String,
        soundUri: String, soundTitle: String, snoozeMinutes: Int, vibrate: Boolean, fadeIn: Boolean,
        isTimer: Boolean
    ) {
        val i = Intent(this, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_STOP
            putExtra("id", id)
            putExtra("hour", hour)
            putExtra("minute", minute)
            putExtra("daysMask", mask)
            putExtra("label", label)
            putExtra("soundUri", soundUri)
            putExtra("soundTitle", soundTitle)
            putExtra("snoozeMinutes", snoozeMinutes)
            putExtra("vibrate", vibrate)
            putExtra("fadeIn", fadeIn)
            putExtra("isTimer", isTimer)
        }
        sendBroadcast(i)
    }

    private fun sendSnoozeBroadcast(
        id: Int, hour: Int, minute: Int, mask: Int, label: String,
        soundUri: String, soundTitle: String, snoozeMinutes: Int, vibrate: Boolean, fadeIn: Boolean,
        isTimer: Boolean
    ) {
        val i = Intent(this, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_SNOOZE
            putExtra("id", id)
            putExtra("hour", hour)
            putExtra("minute", minute)
            putExtra("daysMask", mask)
            putExtra("label", label)
            putExtra("soundUri", soundUri)
            putExtra("soundTitle", soundTitle)
            putExtra("snoozeMinutes", snoozeMinutes)
            putExtra("vibrate", vibrate)
            putExtra("fadeIn", fadeIn)
            putExtra("isTimer", isTimer)
        }
        sendBroadcast(i)
    }

    override fun onDestroy() {
        if (current?.get() == this) current = null
        super.onDestroy()
    }
}

fun daysText(mask: Int): String {
    val names = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
    val res = mutableListOf<String>()
    for (i in 0..6) {
        if ((mask and (1 shl i)) != 0) res.add(names[i])
    }
    return if (res.size == 7) "Ежедневно" else res.joinToString(", ")
}
