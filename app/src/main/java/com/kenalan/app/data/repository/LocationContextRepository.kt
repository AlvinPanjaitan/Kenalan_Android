package com.kenalan.app.data.repository

import com.kenalan.app.data.remote.api.ExternalApiProvider
import com.kenalan.app.data.remote.api.NominatimApiService
import com.kenalan.app.data.remote.api.OpenMeteoApiService
import com.kenalan.app.domain.model.PlaceNameInfo
import com.kenalan.app.domain.model.WeatherInfo

class LocationContextRepository(
    private val openMeteoApi: OpenMeteoApiService = ExternalApiProvider.openMeteoApi,
    private val nominatimApi: NominatimApiService = ExternalApiProvider.nominatimApi
) {
    suspend fun fetchWeather(lat: Double, lng: Double): WeatherInfo {
        val response = openMeteoApi.getCurrentWeather(latitude = lat, longitude = lng)
        val current = response.currentWeather
            ?: throw IllegalStateException("Data cuaca tidak tersedia.")
        return WeatherInfo(
            temperatureC = current.temperature,
            weatherCode = current.weatherCode,
            isDay = current.isDay == 1
        )
    }

    suspend fun reverseGeocode(lat: Double, lng: Double): PlaceNameInfo {
        val response = nominatimApi.reverseGeocode(latitude = lat, longitude = lng)
        val addr = response.address

        val spot = listOf(
            response.name,
            addr?.amenity,
            addr?.building,
            addr?.road
        ).firstOrNull { !it.isNullOrBlank() }?.trim()

        val area = listOf(
            addr?.suburb,
            addr?.village,
            addr?.neighbourhood,
            addr?.cityDistrict,
            addr?.city
        ).firstOrNull { !it.isNullOrBlank() }?.trim()

        val shortLabel = when {
            !spot.isNullOrBlank() && !area.isNullOrBlank() && !spot.equals(area, ignoreCase = true) ->
                "$spot, $area"
            !spot.isNullOrBlank() -> spot
            !area.isNullOrBlank() -> area
            else -> response.displayName?.substringBefore(",")?.trim().orEmpty()
        }.take(120)

        return PlaceNameInfo(
            shortLabel = shortLabel.ifBlank { "Sekitar kampus" },
            areaName = area.orEmpty().ifBlank { shortLabel.ifBlank { "Sekitar kampus" } },
            displayName = response.displayName.orEmpty()
        )
    }
}
