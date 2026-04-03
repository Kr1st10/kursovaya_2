package com.example.kurs_t2.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.kurs_t2.network.City
import com.example.kurs_t2.network.CityApiService
import com.example.kurs_t2.network.CurrentWeather
import com.example.kurs_t2.network.CurrentWeatherDto
import com.example.kurs_t2.network.DailyForecastItem
import com.example.kurs_t2.network.DailyWeatherDto
import com.example.kurs_t2.network.HourlyForecastItem
import com.example.kurs_t2.network.HourlyWeatherDto
import com.example.kurs_t2.network.WeatherApiService
import com.example.kurs_t2.network.WeatherDetails
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.nio.charset.StandardCharsets
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlin.math.min

private val Context.savedCitiesDataStore by preferencesDataStore(name = "saved_cities")

class CityNotFoundException : Exception()

class MissingApiKeyException : Exception()

class SavedCityNotFoundException : Exception()

class CitiesRepository(
    private val context: Context,
    private val gson: Gson,
    private val cityApiService: CityApiService,
    private val weatherApiService: WeatherApiService,
    private val apiKey: String,
) {
    private val savedCitiesKey = stringPreferencesKey("saved_cities_json")
    private val cityListType = object : TypeToken<List<City>>() {}.type

    fun observeSavedCities(): Flow<List<City>> {
        return context.savedCitiesDataStore.data.map { preferences ->
            decodeCities(preferences[savedCitiesKey])
        }
    }

    suspend fun searchCities(query: String): List<City> {
        if (apiKey.isBlank()) {
            throw MissingApiKeyException()
        }

        val cities = cityApiService.searchCities(query.trim())
            .mapNotNull { cityDto ->
                val name = cityDto.name?.trim().takeUnless { it.isNullOrEmpty() } ?: return@mapNotNull null
                val latitude = cityDto.latitude ?: return@mapNotNull null
                val longitude = cityDto.longitude ?: return@mapNotNull null
                City(
                    id = createCityId(latitude, longitude),
                    name = name,
                    country = cityDto.country?.trim().takeUnless { it.isNullOrEmpty() },
                    latitude = latitude,
                    longitude = longitude,
                )
            }
            .distinctBy { "${it.latitude},${it.longitude}" }
            .sortedWith(compareBy<City> { it.name.lowercase() }.thenBy { it.country ?: "" })

        if (cities.isEmpty()) {
            throw CityNotFoundException()
        }

        return cities
    }

    suspend fun saveCity(city: City) {
        context.savedCitiesDataStore.edit { preferences ->
            val currentCities = decodeCities(preferences[savedCitiesKey])
            if (currentCities.any { it.latitude == city.latitude && it.longitude == city.longitude }) {
                return@edit
            }
            preferences[savedCitiesKey] = gson.toJson(currentCities + city, cityListType)
        }
    }

    suspend fun deleteCity(cityId: String) {
        context.savedCitiesDataStore.edit { preferences ->
            val updatedCities = decodeCities(preferences[savedCitiesKey]).filterNot { it.id == cityId }
            if (updatedCities.isEmpty()) {
                preferences.remove(savedCitiesKey)
            } else {
                preferences[savedCitiesKey] = gson.toJson(updatedCities, cityListType)
            }
        }
    }

    suspend fun getSavedCity(cityId: String): City {
        return observeSavedCities().first().firstOrNull { it.id == cityId } ?: throw SavedCityNotFoundException()
    }

    suspend fun getCurrentWeather(city: City): CurrentWeather {
        return getWeatherDetails(city).currentWeather
    }

    suspend fun getWeatherDetails(city: City): WeatherDetails {
        val response = weatherApiService.getForecast(
            latitude = city.latitude,
            longitude = city.longitude,
            current = "temperature_2m,apparent_temperature,weather_code,wind_speed_10m",
            hourly = "temperature_2m,precipitation_probability,wind_speed_10m,weather_code",
            daily = "temperature_2m_min,temperature_2m_max,weather_code,precipitation_probability_max",
            forecastDays = 7,
        )

        val currentWeather = response.current.toCurrentWeather()
        return WeatherDetails(
            city = city,
            currentWeather = currentWeather,
            hourlyForecast = response.hourly.toHourlyForecast(currentWeather.time),
            dailyForecast = response.daily.toDailyForecast(),
        )
    }

    private fun decodeCities(rawJson: String?): List<City> {
        if (rawJson.isNullOrBlank()) {
            return emptyList()
        }

        return runCatching {
            gson.fromJson<List<City>>(rawJson, cityListType).orEmpty()
        }.getOrDefault(emptyList())
    }

    private fun createCityId(latitude: Double, longitude: Double): String {
        val source = "$latitude,$longitude"
        return UUID.nameUUIDFromBytes(source.toByteArray(StandardCharsets.UTF_8)).toString()
    }
}

private fun CurrentWeatherDto?.toCurrentWeather(): CurrentWeather {
    val dto = this ?: throw IllegalStateException("Missing current weather")
    return CurrentWeather(
        time = dto.time ?: throw IllegalStateException("Missing current weather time"),
        temperature = dto.temperature ?: throw IllegalStateException("Missing current temperature"),
        feelsLike = dto.feelsLike ?: throw IllegalStateException("Missing feels like temperature"),
        weatherCode = dto.weatherCode ?: throw IllegalStateException("Missing weather code"),
        windSpeed = dto.windSpeed ?: throw IllegalStateException("Missing wind speed"),
    )
}

private fun HourlyWeatherDto?.toHourlyForecast(currentTime: String): List<HourlyForecastItem> {
    val dto = this ?: return emptyList()
    val times = dto.time.orEmpty()
    val temperatures = dto.temperature.orEmpty()
    val precipitation = dto.precipitationProbability.orEmpty()
    val windSpeeds = dto.windSpeed.orEmpty()
    val weatherCodes = dto.weatherCode.orEmpty()
    val itemCount = listOf(
        times.size,
        temperatures.size,
        precipitation.size,
        windSpeeds.size,
        weatherCodes.size,
    ).minOrNull() ?: 0

    if (itemCount == 0) {
        return emptyList()
    }

    val startIndex = times.indexOf(currentTime).takeIf { it >= 0 } ?: 0
    val endIndex = min(startIndex + 24, itemCount)

    return (startIndex until endIndex).map { index ->
        HourlyForecastItem(
            time = times[index],
            temperature = temperatures[index],
            precipitationProbability = precipitation[index],
            windSpeed = windSpeeds[index],
            weatherCode = weatherCodes[index],
        )
    }
}

private fun DailyWeatherDto?.toDailyForecast(): List<DailyForecastItem> {
    val dto = this ?: return emptyList()
    val dates = dto.time.orEmpty()
    val tempMin = dto.tempMin.orEmpty()
    val tempMax = dto.tempMax.orEmpty()
    val weatherCodes = dto.weatherCode.orEmpty()
    val precipitation = dto.precipitationProbabilityMax.orEmpty()
    val itemCount = listOf(
        dates.size,
        tempMin.size,
        tempMax.size,
        weatherCodes.size,
        precipitation.size,
    ).minOrNull() ?: 0

    return (0 until min(itemCount, 7)).map { index ->
        DailyForecastItem(
            date = dates[index],
            tempMin = tempMin[index],
            tempMax = tempMax[index],
            weatherCode = weatherCodes[index],
            precipitationProbabilityMax = precipitation[index],
        )
    }
}
