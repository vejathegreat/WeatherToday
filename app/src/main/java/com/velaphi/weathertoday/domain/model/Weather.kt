package com.velaphi.weathertoday.domain.model

data class Coordinates(val latitude: Double, val longitude: Double)

data class City(
    val name: String,
    val region: String?,
    val country: String,
    val coordinates: Coordinates
)

enum class Condition { Clear, Clouds, Rain, Thunderstorm, Snow, Mist }

enum class TemperatureUnit { Celsius, Fahrenheit }

/** Everything the screen shows. Values are metric; times are epoch seconds. */
data class WeatherReport(
    /** The city that was asked for, or null when this is for the device's location. */
    val city: City?,
    val placeName: String,
    val utcOffsetSeconds: Int,
    val fetchedAt: Long,
    val current: CurrentWeather,
    val hourly: List<HourlyForecast>,
    val daily: List<DailyForecast>
)

data class CurrentWeather(
    val temperature: Double,
    val feelsLike: Double,
    val description: String,
    val condition: Condition,
    val isNight: Boolean,
    val humidity: Int,
    val pressure: Int,
    val windSpeed: Double,
    val visibilityMeters: Int?,
    val sunrise: Long,
    val sunset: Long
)

data class HourlyForecast(
    val time: Long,
    val temperature: Double,
    val condition: Condition,
    val isNight: Boolean,
    val rainChance: Int
)

data class DailyForecast(
    val time: Long,
    val low: Double,
    val high: Double,
    val condition: Condition,
    val rainChance: Int
)

enum class WeatherError { PermissionRequired, LocationUnavailable, Offline, InvalidApiKey, Service }

class WeatherException(val error: WeatherError, cause: Throwable? = null) :
    Exception(error.name, cause)
