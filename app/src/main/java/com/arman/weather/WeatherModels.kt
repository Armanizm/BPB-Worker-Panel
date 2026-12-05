package com.arman.weather

import java.util.Locale

/** A place the user can look up. */
data class City(
    val name: String,
    val region: String? = null,
    val country: String? = null,
    val latitude: Double,
    val longitude: Double
) {
    val subtitle: String
        get() = listOfNotNull(region, country)
            .filter { it.isNotBlank() && it != name }
            .distinct()
            .joinToString(" • ")
}

val DEFAULT_CITY = City(
    name = "تهران",
    region = null,
    country = "ایران",
    latitude = 35.6892,
    longitude = 51.3890
)

data class CurrentWeather(
    val time: String,
    val temperature: Double,
    val feelsLike: Double,
    val humidity: Int,
    val weatherCode: Int,
    val windSpeed: Double
)

data class HourlyItem(
    val label: String,
    val temperature: Double,
    val weatherCode: Int
)

data class DailyItem(
    val dayLabel: String,
    val dateLabel: String,
    val weatherCode: Int,
    val maxTemp: Double,
    val minTemp: Double
)

data class WeatherData(
    val current: CurrentWeather,
    val hourly: List<HourlyItem>,
    val daily: List<DailyItem>,
    val timezone: String
) {
    val weekMin: Double
        get() = daily.minOfOrNull { it.minTemp } ?: 0.0

    val weekMax: Double
        get() = daily.maxOfOrNull { it.maxTemp } ?: 1.0
}

data class WeatherInfo(
    val label: String,
    val emoji: String
)

/** WMO weather interpretation codes used by Open-Meteo. */
fun weatherInfo(code: Int): WeatherInfo = when (code) {
    0 -> WeatherInfo("آفتابی", "☀️")
    1 -> WeatherInfo("کمی ابری", "🌤️")
    2 -> WeatherInfo("نیمه ابری", "⛅")
    3 -> WeatherInfo("ابری", "☁️")
    45, 48 -> WeatherInfo("مه‌آلود", "🌫️")
    51, 53, 55 -> WeatherInfo("باران ریز", "🌦️")
    56, 57 -> WeatherInfo("باران یخ‌زده", "🌧️")
    61, 63, 65 -> WeatherInfo("بارانی", "🌧️")
    66, 67 -> WeatherInfo("باران یخ‌زده", "🌨️")
    71, 73, 75, 77 -> WeatherInfo("برفی", "❄️")
    80, 81, 82 -> WeatherInfo("رگبار باران", "🌦️")
    85, 86 -> WeatherInfo("رگبار برف", "🌨️")
    95 -> WeatherInfo("رعد و برق", "⛈️")
    96, 99 -> WeatherInfo("رعد و برق با تگرگ", "⛈️")
    else -> WeatherInfo("نامشخص", "🌡️")
}

object Fmt {
    private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

    /** Converts Latin digits to Persian digits. */
    fun fa(value: String): String {
        val builder = StringBuilder(value.length)
        for (ch in value) {
            builder.append(if (ch in '0'..'9') persianDigits[ch - '0'] else ch)
        }
        return builder.toString()
    }

    fun temp(value: Double): String = fa(String.format(Locale.US, "%.0f", value))

    fun whole(value: Double): String = fa(String.format(Locale.US, "%.0f", value))
}
