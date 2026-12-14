import androidx.activity.compose.rememberLauncherForActivityResult
package com.example.materialalarm

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import java.lang.ref.WeakReference
import java.util.Calendar
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialAlarmApp()
        }
    }
}

@Composable
fun rememberMaterial3ColorScheme(): ColorScheme {
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    return when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (dark) dynamicDarkColorScheme(context)
            else dynamicLightColorScheme(context)
        }
        dark -> darkColorScheme()
        else -> lightColorScheme()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaterialAlarmApp() {
    val context = LocalContext.current
    val colorScheme = rememberMaterial3ColorScheme()

    val notifPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    var alarms by remember { mutableStateOf(AlarmStorage.load(context)) }
    var showDialog by remember { mutableStateOf(false) }

    fun updateAlarms(newList: List<AlarmItem>) {
        alarms = newList
        AlarmStorage.save(context, newList)
        newList.forEach { AlarmScheduler.schedule(context, it) }
    }

    MaterialTheme(colorScheme = colorScheme) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            "Мой будильник",
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp
                        )
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { showDialog = true },
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Добавить")
                }
            }
        ) { padding ->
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

        if (showDialog) {
            AddAlarmDialog(
                onDismiss = { showDialog = false },
                onAdd = { hour, minute, daysMask, label ->
                    val newAlarm = AlarmItem(
                        id = (System.currentTimeMillis() % Int.MAX_VALUE).toInt(),
                        hour = hour,
                        minute = minute,
                        enabled = true,
                        daysMask = daysMask,
                        label = label.ifBlank { "Будильник" }
                    )
                    updateAlarms(alarms + newAlarm)
                    showDialog = false
                }
            )
        }
    }
}

@Composable
fun AlarmCard(
    alarm: AlarmItem,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    ElevatedCard(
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
                    text = String.format(
                        Locale.getDefault(),
                        "%02d:%02d",
                        alarm.hour,
                        alarm.minute
                    ),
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddAlarmDialog(
    onDismiss: () -> Unit,
    onAdd: (hour: Int, minute: Int, daysMask: Int, label: String) -> Unit
) {
    val state = rememberTimePickerState(
        initialHour = 7,
        initialMinute = 0,
        is24Hour = true
    )
    var label by remember { mutableStateOf("Будильник") }
    var daysMask by remember { mutableStateOf(0) }
    val dayNames = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            tonalElevation = 6.dp,
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "Новый будильник",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(12.dp))
                TimePicker(state = state)
                Spacer(Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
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

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Отмена") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onAdd(state.hour, state.minute, daysMask, label) },
                        shape = RoundedCornerShape(16.dp)
                    ) { Text("Сохранить") }
                }
            }
        }
    }
}

@Composable
fun RingActivityScreen(hour: Int, minute: Int, label: String, onStop: () -> Unit, onSnooze: () -> Unit) {
    val colorScheme = rememberMaterial3ColorScheme()
    val now = remember { Calendar.getInstance() }
    val currentHour = if (hour < 0) now.get(Calendar.HOUR_OF_DAY) else hour
    val currentMinute = if (minute < 0) now.get(Calendar.MINUTE) else minute

    MaterialTheme(colorScheme = colorScheme) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surface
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
                        text = String.format(Locale.getDefault(), "%02d:%02d", currentHour, currentMinute),
                        fontSize = 80.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Пора вставать!",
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
                        Text("Отложить на 5 минут", fontSize = 18.sp)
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

        setContent {
            RingActivityScreen(
                hour = hour,
                minute = minute,
                label = label,
                onStop = {
                    AlarmSoundController.stop(this)
                    sendStopBroadcast(id, hour, minute, daysMask, label)
                    finish()
                },
                onSnooze = {
                    AlarmSoundController.stop(this)
                    sendSnoozeBroadcast(id, hour, minute, daysMask, label)
                    finish()
                }
            )
        }
    }

    private fun sendStopBroadcast(id: Int, hour: Int, minute: Int, mask: Int, label: String) {
        val i = android.content.Intent(this, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_STOP
            putExtra("id", id)
            putExtra("hour", hour)
            putExtra("minute", minute)
            putExtra("daysMask", mask)
            putExtra("label", label)
        }
        sendBroadcast(i)
    }

    private fun sendSnoozeBroadcast(id: Int, hour: Int, minute: Int, mask: Int, label: String) {
        val i = android.content.Intent(this, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_SNOOZE
            putExtra("id", id)
            putExtra("hour", hour)
            putExtra("minute", minute)
            putExtra("daysMask", mask)
            putExtra("label", label)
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
