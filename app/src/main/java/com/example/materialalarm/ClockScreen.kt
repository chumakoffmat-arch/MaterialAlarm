package com.example.materialalarm

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class WorldClockItem(
    val id: Int,
    val zoneId: String,
    val label: String
)

data class CityPreset(
    val label: String,
    val zoneId: String
)

val CITY_PRESETS = listOf(
    CityPreset("Москва", "Europe/Moscow"),
    CityPreset("Санкт-Петербург", "Europe/Moscow"),
    CityPreset("Калининград", "Europe/Kaliningrad"),
    CityPreset("Самара", "Europe/Samara"),
    CityPreset("Екатеринбург", "Asia/Yekaterinburg"),
    CityPreset("Омск", "Asia/Omsk"),
    CityPreset("Новосибирск", "Asia/Novosibirsk"),
    CityPreset("Красноярск", "Asia/Krasnoyarsk"),
    CityPreset("Иркутск", "Asia/Irkutsk"),
    CityPreset("Якутск", "Asia/Yakutsk"),
    CityPreset("Владивосток", "Asia/Vladivostok"),
    CityPreset("Магадан", "Asia/Magadan"),
    CityPreset("Петропавловск-Камчатский", "Asia/Kamchatka"),
    CityPreset("Минск", "Europe/Minsk"),
    CityPreset("Киев", "Europe/Kyiv"),
    CityPreset("Алматы", "Asia/Almaty"),
    CityPreset("Ташкент", "Asia/Tashkent"),
    CityPreset("Тбилиси", "Asia/Tbilisi"),
    CityPreset("Ереван", "Asia/Yerevan"),
    CityPreset("Баку", "Asia/Baku"),
    CityPreset("Стамбул", "Europe/Istanbul"),
    CityPreset("Дубай", "Asia/Dubai"),
    CityPreset("Лондон", "Europe/London"),
    CityPreset("Париж", "Europe/Paris"),
    CityPreset("Берлин", "Europe/Berlin"),
    CityPreset("Рим", "Europe/Rome"),
    CityPreset("Мадрид", "Europe/Madrid"),
    CityPreset("Нью-Йорк", "America/New_York"),
    CityPreset("Лос-Анджелес", "America/Los_Angeles"),
    CityPreset("Чикаго", "America/Chicago"),
    CityPreset("Торонто", "America/Toronto"),
    CityPreset("Мехико", "America/Mexico_City"),
    CityPreset("Сан-Паулу", "America/Sao_Paulo"),
    CityPreset("Буэнос-Айрес", "America/Argentina/Buenos_Aires"),
    CityPreset("Пекин", "Asia/Shanghai"),
    CityPreset("Шанхай", "Asia/Shanghai"),
    CityPreset("Гонконг", "Asia/Hong_Kong"),
    CityPreset("Токио", "Asia/Tokyo"),
    CityPreset("Сеул", "Asia/Seoul"),
    CityPreset("Сингапур", "Asia/Singapore"),
    CityPreset("Дели", "Asia/Kolkata"),
    CityPreset("Бангкок", "Asia/Bangkok"),
    CityPreset("Сидней", "Australia/Sydney"),
    CityPreset("Мельбурн", "Australia/Melbourne"),
    CityPreset("Окленд", "Pacific/Auckland"),
    CityPreset("Гонолулу", "Pacific/Honolulu")
)

object WorldClockStorage {
    private const val PREF = "world_clocks_pref"
    private const val KEY = "world_clocks_json"

    fun load(context: Context): List<WorldClockItem> {
        val raw = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .getString(KEY, "[]") ?: "[]"
        val arr = JSONArray(raw)
        val list = mutableListOf<WorldClockItem>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(
                WorldClockItem(
                    id = o.getInt("id"),
                    zoneId = o.getString("zoneId"),
                    label = o.getString("label")
                )
            )
        }
        return list
    }

    fun save(context: Context, items: List<WorldClockItem>) {
        val arr = JSONArray()
        items.forEach {
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("zoneId", it.zoneId)
                put("label", it.label)
            })
        }
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, arr.toString())
            .apply()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClockScreen(
    worldClocks: List<WorldClockItem>,
    settings: AppSettings = AppSettings(),
    onDelete: (WorldClockItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var now by remember { mutableStateOf(ZonedDateTime.now()) }
    var savedCity by remember { mutableStateOf(WeatherStorage.loadCity(context)) }
    var weather by remember { mutableStateOf<WeatherData?>(null) }
    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showCityDialog by remember { mutableStateOf(false) }
    var locatingGps by remember { mutableStateOf(false) }

    val locLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        scope.launch {
            locatingGps = true
            errorMsg = null
            val detected = LocationHelper.resolveLocation(context, allowGps = granted)
            locatingGps = false
            if (detected != null) {
                savedCity = detected
                WeatherStorage.saveCity(context, detected)
            } else {
                errorMsg = "Не удалось определить местоположение"
            }
        }
    }

    val requestMyLocation: () -> Unit = {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (fine || coarse) {
            scope.launch {
                locatingGps = true
                errorMsg = null
                val detected = LocationHelper.resolveLocation(context, allowGps = true)
                locatingGps = false
                if (detected != null) {
                    savedCity = detected
                    WeatherStorage.saveCity(context, detected)
                } else {
                    errorMsg = "Не удалось определить местоположение"
                }
            }
        } else {
            locLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    fun refreshWeather(city: SavedCity = savedCity) {
        scope.launch {
            loading = true
            errorMsg = null
            try {
                weather = WeatherApi.fetchWeather(city.lat, city.lon, city.name)
            } catch (e: Exception) {
                errorMsg = "Не удалось загрузить погоду: ${e.localizedMessage ?: "ошибка сети"}"
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        refreshWeather()
        while (true) {
            now = ZonedDateTime.now()
            delay(1000L)
        }
    }

    LaunchedEffect(savedCity) {
        refreshWeather(savedCity)
        while (true) {
            delay(15 * 60 * 1000L)
            refreshWeather(savedCity)
        }
    }

    val timeSecondsFormatter = remember { DateTimeFormatter.ofPattern("HH:mm:ss", Locale.getDefault()) }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale("ru")) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp)
    ) {
        item {
            GlassCard(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Местное время • ${ZoneId.systemDefault().id}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(Modifier.height(8.dp))
                    if (settings.showAnalogLocal) {
                        Spacer(Modifier.height(6.dp))
                        AnalogClock(
                            time = now,
                            modifier = Modifier.size(140.dp),
                            style = settings.analogStyle,
                            primaryColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            surfaceColor = MaterialTheme.colorScheme.primaryContainer,
                            onSurfaceColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = now.format(timeSecondsFormatter),
                        fontSize = 52.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = now.format(dateFormatter).replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        item {
            WeatherCard(
                weather = weather,
                loading = loading,
                errorMsg = errorMsg,
                onRefresh = { refreshWeather() },
                onPickCity = { showCityDialog = true }
            )
        }

        if (worldClocks.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Нажми +, чтобы добавить город",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(worldClocks, key = { it.id }) { item ->
                WorldClockCard(
                    item = item,
                    now = now,
                    showAnalog = settings.showAnalogWorld,
                    analogStyle = settings.analogStyle,
                    onDelete = { onDelete(item) }
                )
            }
        }
    }

    if (showCityDialog) {
        WeatherCityDialog(
            currentCity = savedCity.name,
            locating = locatingGps,
            onUseMyLocation = requestMyLocation,
            onDismiss = { showCityDialog = false },
            onSelect = { newCity ->
                savedCity = newCity
                WeatherStorage.saveCity(context, newCity)
                showCityDialog = false
            }
        )
    }
}

@Composable
fun WeatherCard(
    weather: WeatherData?,
    loading: Boolean,
    errorMsg: String?,
    onRefresh: () -> Unit,
    onPickCity: () -> Unit
) {
    GlassCard(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = onPickCity) {
                    Text(
                        text = weather?.city ?: "Выбрать город",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Default.Refresh, contentDescription = "Обновить погоду")
                }
            }

            when {
                loading && weather == null -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("Загружаю погоду...", style = MaterialTheme.typography.bodyMedium)
                    }
                }

                weather != null -> {
                    val (emoji, desc) = weatherInfo(weather.weatherCode, weather.isDay)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "${weather.temp}°",
                                fontSize = 52.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$emoji $desc",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Ощущается как ${weather.feelsLike}°",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(text = emoji, fontSize = 56.sp)
                    }

                    Text(
                        text = "💧 Влажность: ${weather.humidity}%  •  💨 Ветер: ${Math.round(weather.windSpeed)} км/ч",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "🌅 Восход: ${weather.sunrise}   🌇 Закат: ${weather.sunset}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        weather.forecast.forEach { day ->
                            val (dEmoji, _) = weatherInfo(day.code, true)
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(day.dayLabel, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(dEmoji, fontSize = 20.sp)
                                Text("${day.maxTemp}°", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text("${day.minTemp}°", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    errorMsg?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                else -> {
                    Text(
                        text = errorMsg ?: "Нажми на обновить, чтобы загрузить погоду",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherCityDialog(
    currentCity: String,
    locating: Boolean = false,
    onUseMyLocation: () -> Unit = {},
    onDismiss: () -> Unit,
    onSelect: (SavedCity) -> Unit
) {
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<GeoCity>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            tonalElevation = 6.dp,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Город для погоды", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Сейчас: $currentCity",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = onUseMyLocation,
                    enabled = !locating,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (locating) "Определяю..." else "📍 Моё местоположение (GPS / сеть)")
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Поиск города (например, Казань)") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        if (query.isNotBlank()) {
                            scope.launch {
                                searching = true
                                error = null
                                try {
                                    results = WeatherApi.searchCities(query.trim())
                                    if (results.isEmpty()) error = "Ничего не найдено"
                                } catch (e: Exception) {
                                    error = "Ошибка поиска: ${e.localizedMessage}"
                                } finally {
                                    searching = false
                                }
                            }
                        }
                    },
                    enabled = !searching && query.isNotBlank(),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (searching) "Ищу..." else "Найти")
                }

                error?.let { err ->
                    Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(results) { city ->
                        TextButton(
                            onClick = {
                                onSelect(SavedCity(city.name, city.lat, city.lon))
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(city.name, fontWeight = FontWeight.SemiBold)
                                Text(
                                    city.displayName(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Start
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Закрыть") }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorldClockCard(
    item: WorldClockItem,
    now: ZonedDateTime,
    showAnalog: Boolean = true,
    analogStyle: Int = 0,
    onDelete: () -> Unit
) {
    val zone = remember(item.zoneId) {
        runCatching { ZoneId.of(item.zoneId) }.getOrElse { ZoneId.systemDefault() }
    }
    val targetTime = remember(now, zone) { now.withZoneSameInstant(zone) }
    val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm:ss", Locale.getDefault()) }
    val dateFmt = remember { DateTimeFormatter.ofPattern("d MMM", Locale("ru")) }

    val diff = remember(now, targetTime) {
        Duration.between(now, targetTime).toHours()
    }
    val dayDiff = remember(now, targetTime) {
        targetTime.toLocalDate().toEpochDay() - now.toLocalDate().toEpochDay()
    }
    val dayLabel = when (dayDiff) {
        0L -> "Сегодня"
        1L -> "Завтра"
        -1L -> "Вчера"
        else -> if (dayDiff > 0) "+$dayDiff дн." else "$dayDiff дн."
    }
    val diffText = when {
        diff == 0L -> "То же время"
        diff > 0 -> "+$diff ч"
        else -> "$diff ч"
    }
    val isDay = targetTime.hour in 6..21
    val dayNight = if (isDay) "☀️ День" else "🌙 Ночь"

    GlassCard(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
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
                    text = item.label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "$dayLabel, ${targetTime.format(dateFmt)} • $diffText • $dayNight",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (showAnalog) {
                AnalogClock(
                    time = targetTime,
                    modifier = Modifier.size(54.dp).padding(end = 8.dp),
                    style = analogStyle
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = targetTime.format(timeFmt),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.width(4.dp))
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Удалить",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddWorldClockDialog(
    existing: List<WorldClockItem>,
    onDismiss: () -> Unit,
    onAdd: (CityPreset) -> Unit
) {
    var query by remember { mutableStateOf("") }

    val filtered = remember(query) {
        val q = query.trim().lowercase(Locale.getDefault())
        val base = if (q.isEmpty()) {
            CITY_PRESETS
        } else {
            CITY_PRESETS.filter {
                it.label.lowercase(Locale.getDefault()).contains(q) ||
                    it.zoneId.lowercase(Locale.getDefault()).contains(q)
            }
        }
        val list = base.toMutableList()
        if (q.isNotEmpty() && list.none { it.zoneId.equals(query.trim(), ignoreCase = true) }) {
            val valid = runCatching { ZoneId.of(query.trim()) }.isSuccess
            if (valid) {
                list.add(0, CityPreset(query.trim(), query.trim()))
            }
        }
        list
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            tonalElevation = 6.dp,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    "Добавить город",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Поиск города или пояса") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filtered) { preset ->
                        val already = existing.any { it.zoneId == preset.zoneId }
                        TextButton(
                            onClick = { onAdd(preset) },
                            enabled = !already,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(preset.label)
                                Text(
                                    preset.zoneId,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Закрыть") }
                }
            }
        }
    }
}
