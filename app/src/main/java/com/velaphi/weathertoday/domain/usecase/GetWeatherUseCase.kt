package com.velaphi.weathertoday.domain.usecase

import com.velaphi.weathertoday.domain.model.City
import com.velaphi.weathertoday.domain.model.Coordinates
import com.velaphi.weathertoday.domain.model.WeatherError
import com.velaphi.weathertoday.domain.model.WeatherException
import com.velaphi.weathertoday.domain.model.WeatherReport
import com.velaphi.weathertoday.domain.repository.LocationProvider
import com.velaphi.weathertoday.domain.repository.WeatherRepository
import com.velaphi.weathertoday.domain.repository.WeatherStore

/** Loads weather for [City], or for the device's location when it is null, and saves it for offline use. */
class GetWeatherUseCase(
    private val repository: WeatherRepository,
    private val locationProvider: LocationProvider,
    private val store: WeatherStore
) {
    suspend operator fun invoke(city: City?): WeatherReport {
        val coordinates = city?.coordinates ?: deviceLocation()
        return repository.getWeather(coordinates, city).also { store.saveReport(it) }
    }

    private suspend fun deviceLocation(): Coordinates {
        if (!locationProvider.hasPermission()) {
            throw WeatherException(WeatherError.PermissionRequired)
        }
        return locationProvider.currentLocation()
            ?: throw WeatherException(WeatherError.LocationUnavailable)
    }
}
