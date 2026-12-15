package com.example.materialalarm

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ScheduleEditorScreen(onClose: () -> Unit) {
    val context = LocalContext.current
    var schedule by remember { mutableStateOf(ScheduleStorage.load(context)) }
    var selectedDay by remember { mutableIntStateOf(1) }
    var editingLesson by remember { mutableStateOf<Lesson?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var editIndex by remember { mutableIntStateOf(-1) }

    val dayNames = listOf(1 to "Пн", 2 to "Вт", 3 to "Ср", 4 to "Чт", 5 to "Пт", 6 to "Сб", 0 to "Вс")
    val lessons = schedule[selectedDay] ?: emptyList()

    fun persist(newMap: Map<Int, List<Lesson>>) {
        schedule = newMap
        ScheduleStorage.save(context, newMap)
        ScheduleWidgetProvider.updateAll(context)
        LessonNotifier.scheduleAll(context)
        ScheduleWidgetScheduler.scheduleNext(context)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Расписание", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onClose) { Icon(Icons.Default.Close, null) }
                },
                actions = {
                    TextButton(onClick = {
                        ScheduleStorage.reset(context)
                        persist(ScheduleStorage.load(context))
                    }) { Text("Сброс") }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().padding(16.dp)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                dayNames.forEach { (d, name) ->
                    FilterChip(
                        selected = selectedDay == d,
                        onClick = { selectedDay = d },
                        label = { Text(name) }
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(lessons) { idx, lesson ->
                    ElevatedCard(
                        onClick = {
                            editIndex = idx
                            editingLesson = lesson
                            showDialog = true
                        },
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(lesson.icon, fontSize = 22.sp)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(lesson.short, fontWeight = FontWeight.SemiBold)
                                Text(
                                    lesson.time,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = {
                                val newList = lessons.toMutableList().apply { removeAt(idx) }
                                persist(schedule + (selectedDay to newList))
                            }) {
                                Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
                item {
                    OutlinedButton(
                        onClick = {
                            editIndex = -1
                            editingLesson = null
                            showDialog = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) { Text("Добавить урок") }
                }
            }
        }
    }

    if (showDialog) {
        LessonEditDialog(
            initial = editingLesson,
            onDismiss = { showDialog = false },
            onSave = { lesson ->
                val list = lessons.toMutableList()
                if (editIndex >= 0) list[editIndex] = lesson else list.add(lesson)
                persist(schedule + (selectedDay to list))
                showDialog = false
            }
        )
    }
}

@Composable
fun LessonEditDialog(initial: Lesson?, onDismiss: () -> Unit, onSave: (Lesson) -> Unit) {
    var short by remember { mutableStateOf(initial?.short ?: "") }
    var start by remember { mutableStateOf(initial?.start ?: "08:00") }
    var end by remember { mutableStateOf(initial?.end ?: "08:45") }
    var icon by remember { mutableStateOf(initial?.icon ?: "📘") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(
                Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    if (initial == null) "Новый урок" else "Изменить урок",
                    style = MaterialTheme.typography.titleLarge
                )
                OutlinedTextField(
                    value = short,
                    onValueChange = { short = it },
                    label = { Text("Название (кратко)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = start,
                        onValueChange = { start = it },
                        label = { Text("Начало") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = end,
                        onValueChange = { end = it },
                        label = { Text("Конец") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = icon,
                    onValueChange = { icon = it },
                    label = { Text("Эмодзи") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Отмена") }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = {
                        val s = short.trim().ifBlank { "Урок" }
                        val st = start.trim().ifBlank { "08:00" }
                        val en = end.trim().ifBlank { "08:45" }
                        onSave(
                            Lesson(
                                name = s,
                                short = s,
                                time = "$st–$en",
                                start = st,
                                end = en,
                                symbol = initial?.symbol ?: "",
                                room = "",
                                icon = icon.trim().ifBlank { "📘" }
                            )
                        )
                    }) { Text("Сохранить") }
                }
            }
        }
    }
}
