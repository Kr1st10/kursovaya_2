package com.example.kurs_t2.network

import com.google.gson.annotations.SerializedName

data class City(
    val id: String,
    val name: String,
    val country: String?,
    val latitude: Double,
    val longitude: Double,
)

data class CurrentWeather(
    val time: String,
    val temperature: Double,
    val feelsLike: Double,
    val weatherCode: Int,
    val windSpeed: Double,
)

data class HourlyForecastItem(
    val time: String,
    val temperature: Double,
    val precipitationProbability: Int,
    val windSpeed: Double,
    val weatherCode: Int,
)

data class DailyForecastItem(
    val date: String,
    val tempMin: Double,
    val tempMax: Double,
    val weatherCode: Int,
    val precipitationProbabilityMax: Int,
)

data class WeatherDetails(
    val city: City,
    val currentWeather: CurrentWeather,
    val hourlyForecast: List<HourlyForecastItem>,
    val dailyForecast: List<DailyForecastItem>,
)

data class CityDto(
    @SerializedName("name") val name: String?,
    @SerializedName("country") val country: String?,
    @SerializedName("latitude") val latitude: Double?,
    @SerializedName("longitude") val longitude: Double?,
)

data class WeatherForecastResponseDto(
    @SerializedName("current") val current: CurrentWeatherDto?,
    @SerializedName("hourly") val hourly: HourlyWeatherDto?,
    @SerializedName("daily") val daily: DailyWeatherDto?,
)

data class CurrentWeatherDto(
    @SerializedName("time") val time: String?,
    @SerializedName("temperature_2m") val temperature: Double?,
    @SerializedName("apparent_temperature") val feelsLike: Double?,
    @SerializedName("weather_code") val weatherCode: Int?,
    @SerializedName("wind_speed_10m") val windSpeed: Double?,
)

data class HourlyWeatherDto(
    @SerializedName("time") val time: List<String>?,
    @SerializedName("temperature_2m") val temperature: List<Double>?,
    @SerializedName("precipitation_probability") val precipitationProbability: List<Int>?,
    @SerializedName("wind_speed_10m") val windSpeed: List<Double>?,
    @SerializedName("weather_code") val weatherCode: List<Int>?,
)

data class DailyWeatherDto(
    @SerializedName("time") val time: List<String>?,
    @SerializedName("temperature_2m_min") val tempMin: List<Double>?,
    @SerializedName("temperature_2m_max") val tempMax: List<Double>?,
    @SerializedName("weather_code") val weatherCode: List<Int>?,
    @SerializedName("precipitation_probability_max") val precipitationProbabilityMax: List<Int>?,
)
