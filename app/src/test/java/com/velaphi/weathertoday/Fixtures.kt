package com.velaphi.weathertoday

import com.velaphi.weathertoday.domain.model.City
import com.velaphi.weathertoday.domain.model.Condition
import com.velaphi.weathertoday.domain.model.Coordinates
import com.velaphi.weathertoday.domain.model.CurrentWeather
import com.velaphi.weathertoday.domain.model.TemperatureUnit
import com.velaphi.weathertoday.domain.model.WeatherReport
import com.velaphi.weathertoday.domain.repository.LocationProvider
import com.velaphi.weathertoday.domain.repository.SavedWeather
import com.velaphi.weathertoday.domain.repository.WeatherRepository
import com.velaphi.weathertoday.domain.repository.WeatherStore

val capeTown = City("Cape Town", "Western Cape", "ZA", Coordinates(-33.9, 18.4))

fun report(city: City? = null, temperature: Double = 20.0) = WeatherReport(
    city = city,
    placeName = city?.name ?: "Soweto",
    utcOffsetSeconds = 7200,
    fetchedAt = 0,
    current = CurrentWeather(
        temperature, 19.0, "Clear sky", Condition.Clear, false, 40, 1015, 3.0, 10_000, 0, 1
    ),
    hourly = emptyList(),
    daily = emptyList()
)

class FakeRepository : WeatherRepository {
    var weather: suspend (City?) -> WeatherReport = { report(it) }
    var cities: suspend (String) -> List<City> = { listOf(capeTown) }
    val requestedCoordinates = mutableListOf<Coordinates>()
    val queries = mutableListOf<String>()

    override suspend fun getWeather(coordinates: Coordinates, city: City?): WeatherReport {
        requestedCoordinates += coordinates
        return weather(city)
    }

    override suspend fun searchCities(query: String): List<City> {
        queries += query
        return cities(query)
    }
}

class FakeStore(var saved: SavedWeather = SavedWeather()) : WeatherStore {
    override suspend fun read() = saved
    override suspend fun saveCity(city: City?) { saved = saved.copy(city = city) }
    override suspend fun saveUnit(unit: TemperatureUnit) { saved = saved.copy(unit = unit) }
    override suspend fun saveReport(report: WeatherReport) { saved = saved.copy(report = report) }
}

class FakeLocation(
    var granted: Boolean = true,
    var location: Coordinates? = Coordinates(-26.2, 27.8)
) : LocationProvider {
    override fun hasPermission() = granted
    override suspend fun currentLocation() = location
}
