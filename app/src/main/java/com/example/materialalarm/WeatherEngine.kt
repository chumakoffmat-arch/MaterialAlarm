package com.example.materialalarm

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class ForecastDay(
    val date: String,
    val dayLabel: String,
    val minTemp: Int,
    val maxTemp: Int,
    val code: Int
)

data class WeatherData(
    val city: String,
    val temp: Int,
    val feelsLike: Int,
    val humidity: Int,
    val windSpeed: Double,
    val weatherCode: Int,
    val isDay: Boolean,
    val sunrise: String,
    val sunset: String,
    val forecast: List<ForecastDay>
)

data class GeoCity(
    val name: String,
    val country: String,
    val admin: String,
    val lat: Double,
    val lon: Double
) {
    fun displayName(): String {
        val parts = listOfNotNull(
            name,
            admin.takeIf { it.isNotBlank() && it != name },
            country.takeIf { it.isNotBlank() }
        )
        return parts.joinToString(", ")
    }
}

data class SavedCity(
    val name: String = "Москва",
    val lat: Double = 55.7558,
    val lon: Double = 37.6173
)

object WeatherStorage {
    private const val PREF = "weather_pref"

    fun loadCity(context: Context): SavedCity {
        val p = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        return SavedCity(
            name = p.getString("city", "Москва") ?: "Москва",
            lat = p.getFloat("lat", 55.7558f).toDouble(),
            lon = p.getFloat("lon", 37.6173f).toDouble()
        )
    }

    fun saveCity(context: Context, city: SavedCity) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
            .putString("city", city.name)
            .putFloat("lat", city.lat.toFloat())
            .putFloat("lon", city.lon.toFloat())
            .apply()
    }
}

object WeatherApi {
    private fun httpGet(urlStr: String): String {
        val conn = URL(urlStr).openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        conn.connectTimeout = 10000
        conn.readTimeout = 10000
        conn.setRequestProperty("User-Agent", "MaterialAlarm/1.5")
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            return stream?.bufferedReader()?.use(BufferedReader::readText) ?: ""
        } finally {
            conn.disconnect()
        }
    }

    suspend fun fetchWeather(lat: Double, lon: Double, cityName: String): WeatherData = withContext(Dispatchers.IO) {
        val url = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=$lat&longitude=$lon" +
            "&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code,wind_speed_10m" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset" +
            "&timezone=auto&forecast_days=5"

        var raw = ""
        var lastErr: Exception? = null
        for (attempt in 1..3) {
            try {
                raw = httpGet(url)
                if (raw.isNotBlank()) break
            } catch (e: Exception) {
                lastErr = e
                Thread.sleep(600L * attempt)
            }
        }
        if (raw.isBlank()) throw lastErr ?: Exception("Пустой ответ сервера погоды")
        val json = JSONObject(raw)
        val cur = json.getJSONObject("current")
        val daily = json.getJSONObject("daily")

        val sunrises = daily.getJSONArray("sunrise")
        val sunsets = daily.getJSONArray("sunset")
        fun extractTime(iso: String): String {
            return if (iso.length >= 16) iso.substring(11, 16) else iso
        }

        val dates = daily.getJSONArray("time")
        val codes = daily.getJSONArray("weather_code")
        val maxs = daily.getJSONArray("temperature_2m_max")
        val mins = daily.getJSONArray("temperature_2m_min")

        val days = mutableListOf<ForecastDay>()
        val today = LocalDate.now()
        for (i in 0 until dates.length()) {
            val dateStr = dates.getString(i)
            val localDate = runCatching { LocalDate.parse(dateStr) }.getOrNull()
            val label = when {
                localDate == null -> dateStr
                localDate == today -> "Сегодня"
                localDate == today.plusDays(1) -> "Завтра"
                else -> localDate.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale("ru")))
                    .replaceFirstChar { it.uppercase() }
            }
            days.add(
                ForecastDay(
                    date = dateStr,
                    dayLabel = label,
                    minTemp = Math.round(mins.getDouble(i)).toInt(),
                    maxTemp = Math.round(maxs.getDouble(i)).toInt(),
                    code = codes.getInt(i)
                )
            )
        }

        WeatherData(
            city = cityName,
            temp = Math.round(cur.getDouble("temperature_2m")).toInt(),
            feelsLike = Math.round(cur.getDouble("apparent_temperature")).toInt(),
            humidity = cur.getInt("relative_humidity_2m"),
            windSpeed = cur.getDouble("wind_speed_10m"),
            weatherCode = cur.getInt("weather_code"),
            isDay = cur.getInt("is_day") == 1,
            sunrise = extractTime(sunrises.getString(0)),
            sunset = extractTime(sunsets.getString(0)),
            forecast = days
        )
    }

    suspend fun searchCities(query: String): List<GeoCity> = withContext(Dispatchers.IO) {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=6&language=ru&format=json"
        var raw = ""
        var lastErr: Exception? = null
        for (attempt in 1..3) {
            try {
                raw = httpGet(url)
                if (raw.isNotBlank()) break
            } catch (e: Exception) {
                lastErr = e
                Thread.sleep(600L * attempt)
            }
        }
        if (raw.isBlank()) throw lastErr ?: Exception("Пустой ответ сервера погоды")
        val json = JSONObject(raw)
        val arr = json.optJSONArray("results") ?: return@withContext emptyList()
        val list = mutableListOf<GeoCity>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(
                GeoCity(
                    name = o.optString("name"),
                    country = o.optString("country"),
                    admin = o.optString("admin1"),
                    lat = o.getDouble("latitude"),
                    lon = o.getDouble("longitude")
                )
            )
        }
        list
    }

    suspend fun detectByIp(): SavedCity? = withContext(Dispatchers.IO) {
        try {
            val json = JSONObject(httpGet("https://ipwho.is/"))
            if (!json.optBoolean("success", false)) return@withContext null
            val city = json.optString("city").ifBlank { json.optString("region") }
            val lat = json.optDouble("latitude", Double.NaN)
            val lon = json.optDouble("longitude", Double.NaN)
            if (city.isNotBlank() && !lat.isNaN() && !lon.isNaN()) SavedCity(city, lat, lon) else null
        } catch (_: Exception) {
            null
        }
    }
}

fun weatherInfo(code: Int, isDay: Boolean): Pair<String, String> {
    return when (code) {
        0 -> (if (isDay) "☀️" else "🌙") to (if (isDay) "Ясно" else "Ясно, ночь")
        1 -> "🌤️" to "Преимущественно ясно"
        2 -> "⛅" to "Переменная облачность"
        3 -> "☁️" to "Пасмурно"
        45, 48 -> "🌫️" to "Туман"
        51, 53, 55 -> "🌦️" to "Морось"
        56, 57 -> "🌧️" to "Ледяная морось"
        61, 63, 65 -> "🌧️" to "Дождь"
        66, 67 -> "🌧️" to "Ледяной дождь"
        71, 73, 75 -> "❄️" to "Снег"
        77 -> "❄️" to "Снежные зёрна"
        80, 81, 82 -> "🌦️" to "Ливень"
        85, 86 -> "🌨️" to "Снегопад"
        95 -> "⛈️" to "Гроза"
        96, 99 -> "⛈️" to "Гроза с градом"
        else -> "🌡️" to "Погода"
    }
}
