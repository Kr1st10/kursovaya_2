package com.example.kurs_t2

import android.app.Application
import com.example.kurs_t2.data.CitiesRepository
import com.example.kurs_t2.network.CityApiService
import com.example.kurs_t2.network.WeatherApiService
import com.google.gson.Gson
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class WeatherApplication : Application() {
    val citiesRepository: CitiesRepository by lazy {
        val gson = Gson()
        val cityApiService = Retrofit.Builder()
            .baseUrl("https://api.api-ninjas.com/")
            .addConverterFactory(GsonConverterFactory.create(gson))
            .client(createHttpClient(addApiKeyHeader = true))
            .build()
            .create(CityApiService::class.java)

        val weatherApiService = Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/")
            .addConverterFactory(GsonConverterFactory.create(gson))
            .client(createHttpClient(addApiKeyHeader = false))
            .build()
            .create(WeatherApiService::class.java)

        CitiesRepository(
            context = this,
            gson = gson,
            cityApiService = cityApiService,
            weatherApiService = weatherApiService,
            apiKey = BuildConfig.API_NINJAS_KEY,
        )
    }

    private fun createHttpClient(addApiKeyHeader: Boolean): OkHttpClient {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }

        return OkHttpClient.Builder()
            .addInterceptor(
                Interceptor { chain ->
                    val builder = chain.request().newBuilder()
                    if (addApiKeyHeader && BuildConfig.API_NINJAS_KEY.isNotBlank()) {
                        builder.addHeader("X-Api-Key", BuildConfig.API_NINJAS_KEY)
                    }
                    chain.proceed(builder.build())
                }
            )
            .addInterceptor(loggingInterceptor)
            .build()
    }
}
