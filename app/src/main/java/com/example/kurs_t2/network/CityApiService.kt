package com.example.kurs_t2.network

import retrofit2.http.GET
import retrofit2.http.Query

interface CityApiService {
    @GET("v1/city")
    suspend fun searchCities(
        @Query("name") name: String,
    ): List<CityDto>
}
