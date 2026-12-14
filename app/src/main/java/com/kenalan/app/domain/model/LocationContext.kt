package com.kenalan.app.domain.model

data class WeatherInfo(
    val temperatureC: Double,
    val weatherCode: Int,
    val isDay: Boolean
) {
    val summary: String
        get() = when (weatherCode) {
            0 -> if (isDay) "Cerah" else "Cerah malam"
            1, 2 -> "Cerah berawan"
            3 -> "Berawan"
            45, 48 -> "Berkabut"
            51, 53, 55, 56, 57 -> "Gerimis"
            61, 63, 80, 81 -> "Hujan"
            65, 66, 67, 82 -> "Hujan deras"
            95, 96, 99 -> "Badai petir"
            else -> "Cuaca sekitar"
        }

    val emoji: String
        get() = when (weatherCode) {
            0 -> if (isDay) "☀️" else "🌙"
            1, 2 -> if (isDay) "⛅" else "☁️"
            3 -> "☁️"
            45, 48 -> "🌫️"
            51, 53, 55, 56, 57 -> "🌦️"
            61, 63, 65, 66, 67, 80, 81, 82 -> "🌧️"
            95, 96, 99 -> "⛈️"
            else -> "🌤️"
        }
}

data class PlaceNameInfo(
    val shortLabel: String,
    val areaName: String,
    val displayName: String
)
