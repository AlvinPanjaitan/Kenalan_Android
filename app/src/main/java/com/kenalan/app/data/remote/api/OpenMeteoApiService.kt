package com.kenalan.app.data.remote.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Query

@Serializable
data class OpenMeteoResponse(
    @SerialName("current_weather") val currentWeather: CurrentWeatherDto? = null
)

@Serializable
data class CurrentWeatherDto(
    val temperature: Double = 0.0,
    @SerialName("weathercode") val weatherCode: Int = 0,
    @SerialName("is_day") val isDay: Int = 1
)

interface OpenMeteoApiService {
    @GET("v1/forecast")
    suspend fun getCurrentWeather(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current_weather") currentWeather: Boolean = true,
        @Query("timezone") timezone: String = "auto"
    ): OpenMeteoResponse
}
