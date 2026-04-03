package com.example.kurs_t2.utils

import android.content.Context
import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.core.os.ConfigurationCompat
import com.example.kurs_t2.R
import com.example.kurs_t2.data.CityNotFoundException
import com.example.kurs_t2.data.MissingApiKeyException
import com.example.kurs_t2.data.SavedCityNotFoundException
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.roundToInt
import retrofit2.HttpException

data class UiMessage(
    @param:StringRes val resId: Int,
    val formatArgs: List<Any> = emptyList(),
) {
    fun resolve(context: Context): String = context.getString(resId, *formatArgs.toTypedArray())
}

@Composable
fun UiMessage.asString(): String {
    return resolve(LocalContext.current)
}

fun formatTemperature(resources: Resources, value: Double): String {
    return resources.getString(R.string.temperature_value, value.roundToInt())
}

fun formatWindSpeed(resources: Resources, value: Double): String {
    return resources.getString(R.string.wind_speed_value, value.roundToInt())
}

fun formatPrecipitation(resources: Resources, value: Int): String {
    return resources.getString(R.string.precipitation_value, value)
}

fun formatCoordinates(resources: Resources, latitude: Double, longitude: Double): String {
    return resources.getString(R.string.coordinates_value, latitude, longitude)
}

fun formatDailyTemperatureRange(resources: Resources, maxValue: Double, minValue: Double): String {
    return resources.getString(
        R.string.daily_temperature_range,
        formatTemperature(resources, maxValue),
        formatTemperature(resources, minValue),
    )
}

fun formatHourLabel(resources: Resources, rawValue: String): String {
    val locale = currentLocale(resources)
    return parseDate(rawValue, "yyyy-MM-dd'T'HH:mm", Locale.US)?.let { date ->
        SimpleDateFormat("HH:mm", locale).format(date)
    } ?: rawValue.takeLast(5)
}

fun formatDayLabel(resources: Resources, rawValue: String): String {
    val locale = currentLocale(resources)
    return parseDate(rawValue, "yyyy-MM-dd", Locale.US)?.let { date ->
        SimpleDateFormat("EEE, d MMM", locale).format(date)
            .replaceFirstChar { char ->
                if (char.isLowerCase()) char.titlecase(locale) else char.toString()
            }
    } ?: rawValue
}

@StringRes
fun weatherDescriptionRes(code: Int): Int {
    return when (code) {
        0 -> R.string.weather_clear
        1 -> R.string.weather_mostly_clear
        2 -> R.string.weather_partly_cloudy
        3 -> R.string.weather_overcast
        45, 48 -> R.string.weather_fog
        51, 53, 55 -> R.string.weather_drizzle
        56, 57 -> R.string.weather_freezing_drizzle
        61, 63, 65 -> R.string.weather_rain
        66, 67 -> R.string.weather_freezing_rain
        71, 73, 75 -> R.string.weather_snow
        77 -> R.string.weather_snow_grains
        80, 81, 82 -> R.string.weather_rain_showers
        85, 86 -> R.string.weather_snow_showers
        95 -> R.string.weather_thunderstorm
        96, 99 -> R.string.weather_thunderstorm_hail
        else -> R.string.weather_unknown
    }
}

fun Throwable.toUiMessage(@StringRes defaultResId: Int): UiMessage {
    val resId = when (this) {
        is MissingApiKeyException -> R.string.error_api_key_missing
        is CityNotFoundException -> R.string.error_city_not_found
        is SavedCityNotFoundException -> R.string.error_saved_city_not_found
        is IOException -> R.string.error_check_connection
        is HttpException -> if (code() == 404) R.string.error_city_not_found else defaultResId
        else -> defaultResId
    }
    return UiMessage(resId)
}

private fun currentLocale(resources: Resources): Locale {
    return ConfigurationCompat.getLocales(resources.configuration)[0] ?: Locale.getDefault()
}

private fun parseDate(rawValue: String, pattern: String, locale: Locale) = runCatching {
    SimpleDateFormat(pattern, locale).apply {
        isLenient = false
    }.parse(rawValue)
}.getOrNull()
