package com.arman.weather

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Open-Meteo client. Uses plain HttpURLConnection + org.json so the app needs no
 * extra networking or serialization libraries.
 */
object WeatherApi {

    private const val FORECAST_URL = "https://api.open-meteo.com/v1/forecast"
    private const val GEOCODING_URL = "https://geocoding-api.open-meteo.com/v1/search"
    private const val TIMEOUT_MS = 20000

    suspend fun forecast(city: City): WeatherData = withContext(Dispatchers.IO) {
        val url = FORECAST_URL +
            "?latitude=" + city.latitude +
            "&longitude=" + city.longitude +
            "&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m" +
            "&hourly=temperature_2m,weather_code" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min" +
            "&timezone=auto&forecast_days=7"
        val root = JSONObject(httpGet(url))
        parseWeather(root)
    }

    suspend fun searchCities(query: String): List<City> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext emptyList()
        val encoded = URLEncoder.encode(trimmed, "UTF-8")
        val url = "$GEOCODING_URL?name=$encoded&count=5&language=en&format=json"
        val root = JSONObject(httpGet(url))
        val results = root.optJSONArray("results") ?: return@withContext emptyList()
        val cities = ArrayList<City>(results.length())
        for (i in 0 until results.length()) {
            val item = results.optJSONObject(i) ?: continue
            val name = item.optString("name", "")
            if (name.isBlank()) continue
            val latitude = item.optDouble("latitude", Double.NaN)
            val longitude = item.optDouble("longitude", Double.NaN)
            if (latitude.isNaN() || longitude.isNaN()) continue
            cities.add(
                City(
                    name = name,
                    region = item.optString("admin1", "").takeIf { it.isNotBlank() },
                    country = item.optString("country", "").takeIf { it.isNotBlank() },
                    latitude = latitude,
                    longitude = longitude
                )
            )
        }
        cities
    }

    private fun parseWeather(root: JSONObject): WeatherData {
        val currentObj = root.getJSONObject("current")
        val currentTime = currentObj.optString("time", "")
        val current = CurrentWeather(
            time = currentTime,
            temperature = currentObj.optDouble("temperature_2m", 0.0),
            feelsLike = currentObj.optDouble("apparent_temperature", 0.0),
            humidity = currentObj.optInt("relative_humidity_2m", 0),
            weatherCode = currentObj.optInt("weather_code", 0),
            windSpeed = currentObj.optDouble("wind_speed_10m", 0.0)
        )

        val hourly = ArrayList<HourlyItem>(24)
        val hourlyObj = root.optJSONObject("hourly")
        if (hourlyObj != null) {
            val times = hourlyObj.optJSONArray("time")
            val temps = hourlyObj.optJSONArray("temperature_2m")
            val codes = hourlyObj.optJSONArray("weather_code")
            if (times != null && temps != null && codes != null) {
                val start = hourlyStartIndex(times, currentTime)
                val end = minOf(start + 24, times.length())
                for (i in start until end) {
                    hourly.add(
                        HourlyItem(
                            label = hourLabel(times.optString(i, "")),
                            temperature = temps.optDouble(i, 0.0),
                            weatherCode = codes.optInt(i, 0)
                        )
                    )
                }
            }
        }

        val daily = ArrayList<DailyItem>(7)
        val dailyObj = root.optJSONObject("daily")
        if (dailyObj != null) {
            val dates = dailyObj.optJSONArray("time")
            val codes = dailyObj.optJSONArray("weather_code")
            val maxes = dailyObj.optJSONArray("temperature_2m_max")
            val mins = dailyObj.optJSONArray("temperature_2m_min")
            if (dates != null && codes != null && maxes != null && mins != null) {
                for (i in 0 until dates.length()) {
                    val date = dates.optString(i, "")
                    daily.add(
                        DailyItem(
                            dayLabel = dayLabel(date, i),
                            dateLabel = dateLabel(date),
                            weatherCode = codes.optInt(i, 0),
                            maxTemp = maxes.optDouble(i, 0.0),
                            minTemp = mins.optDouble(i, 0.0)
                        )
                    )
                }
            }
        }

        return WeatherData(
            current = current,
            hourly = hourly,
            daily = daily,
            timezone = root.optString("timezone", "")
        )
    }

    private fun hourlyStartIndex(times: org.json.JSONArray, currentTime: String): Int {
        val key = if (currentTime.length >= 13) currentTime.substring(0, 13) else ""
        if (key.isEmpty()) return 0
        for (i in 0 until times.length()) {
            val time = times.optString(i, "")
            if (time.length >= 13 && time.substring(0, 13) >= key) return i
        }
        return 0
    }

    private fun hourLabel(isoTime: String): String {
        if (isoTime.length >= 16) return isoTime.substring(11, 16)
        return isoTime
    }

    private fun dayLabel(isoDate: String, index: Int): String {
        if (index == 0) return "امروز"
        if (index == 1) return "فردا"
        val parsed = runCatching {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(isoDate)
        }.getOrNull() ?: return isoDate
        val calendar = Calendar.getInstance()
        calendar.time = parsed
        return when (calendar.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SATURDAY -> "شنبه"
            Calendar.SUNDAY -> "یکشنبه"
            Calendar.MONDAY -> "دوشنبه"
            Calendar.TUESDAY -> "سه‌شنبه"
            Calendar.WEDNESDAY -> "چهارشنبه"
            Calendar.THURSDAY -> "پنجشنبه"
            else -> "جمعه"
        }
    }

    private fun dateLabel(isoDate: String): String {
        val parts = isoDate.split("-")
        if (parts.size != 3) return isoDate
        val month = parts[1].toIntOrNull() ?: return isoDate
        val day = parts[2].toIntOrNull() ?: return isoDate
        val months = listOf(
            "ژانویه", "فوریه", "مارس", "آوریل", "مه", "ژوئن",
            "ژوئیه", "اوت", "سپتامبر", "اکتبر", "نوامبر", "دسامبر"
        )
        val monthName = months.getOrElse(month - 1) { "" }
        return "$day $monthName"
    }

    private fun httpGet(url: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "ArmanWeather/1.0 (Android)")
        }
        try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() } ?: ""
            if (status !in 200..299) throw IOException("HTTP $status")
            return body
        } finally {
            connection.disconnect()
        }
    }
}
