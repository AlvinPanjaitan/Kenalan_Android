package com.kenalan.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class LocationContextTest {

    @Test
    fun mapsClearDayAndRainWeatherCodes() {
        val clearDay = WeatherInfo(temperatureC = 30.4, weatherCode = 0, isDay = true)
        assertEquals("Cerah", clearDay.summary)
        assertEquals("☀️", clearDay.emoji)

        val rain = WeatherInfo(temperatureC = 25.1, weatherCode = 61, isDay = true)
        assertEquals("Hujan", rain.summary)
        assertEquals("🌧️", rain.emoji)
    }
}
