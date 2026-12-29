package com.velaphi.weathertoday.domain.repository

import com.velaphi.weathertoday.domain.model.City
import com.velaphi.weathertoday.domain.model.Coordinates
import com.velaphi.weathertoday.domain.model.TemperatureUnit
import com.velaphi.weathertoday.domain.model.WeatherReport

/** Remote weather data. Failures are thrown as WeatherException. */
interface WeatherRepository {
    suspend fun getWeather(coordinates: Coordinates, city: City?): WeatherReport
    suspend fun searchCities(query: String): List<City>
}

interface LocationProvider {
    fun hasPermission(): Boolean
    suspend fun currentLocation(): Coordinates?
}

data class SavedWeather(
    val city: City? = null,
    val unit: TemperatureUnit = TemperatureUnit.Celsius,
    val report: WeatherReport? = null
)

/** What the app remembers between launches. */
interface WeatherStore {
    suspend fun read(): SavedWeather
    suspend fun saveCity(city: City?)
    suspend fun saveUnit(unit: TemperatureUnit)
    suspend fun saveReport(report: WeatherReport)
}
