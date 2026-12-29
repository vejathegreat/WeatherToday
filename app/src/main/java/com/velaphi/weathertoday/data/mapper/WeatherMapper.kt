package com.velaphi.weathertoday.data.mapper

import com.velaphi.weathertoday.data.model.CityResponse
import com.velaphi.weathertoday.data.model.ForecastEntry
import com.velaphi.weathertoday.data.model.ForecastResponse
import com.velaphi.weathertoday.data.model.Weather
import com.velaphi.weathertoday.data.model.WeatherResponse
import com.velaphi.weathertoday.domain.model.City
import com.velaphi.weathertoday.domain.model.Condition
import com.velaphi.weathertoday.domain.model.Coordinates
import com.velaphi.weathertoday.domain.model.CurrentWeather
import com.velaphi.weathertoday.domain.model.DailyForecast
import com.velaphi.weathertoday.domain.model.HourlyForecast
import com.velaphi.weathertoday.domain.model.WeatherReport
import kotlin.math.abs
import kotlin.math.roundToInt

private const val SECONDS_PER_DAY = 86_400L
private const val NOON = SECONDS_PER_DAY / 2
private const val HOURLY_ENTRIES = 8 // 24 hours in three-hour steps
private const val DAYS = 5

fun CityResponse.toCity() = City(name, state, country, Coordinates(latitude, longitude))

fun WeatherResponse.toReport(forecast: ForecastResponse, city: City?, fetchedAt: Long): WeatherReport {
    val weather = weather.firstOrNull()
    return WeatherReport(
        city = city,
        placeName = city?.name ?: name,
        utcOffsetSeconds = timezone,
        fetchedAt = fetchedAt,
        current = CurrentWeather(
            temperature = main.temperature,
            feelsLike = main.feelsLike,
            description = weather?.description.orEmpty().replaceFirstChar { it.uppercase() },
            condition = weather.condition(),
            isNight = weather.isNight(),
            humidity = main.humidity,
            pressure = main.pressure,
            windSpeed = wind.speed,
            visibilityMeters = visibility,
            sunrise = sys.sunrise,
            sunset = sys.sunset
        ),
        hourly = forecast.entries.take(HOURLY_ENTRIES).map { it.toHourly() },
        daily = forecast.entries.toDaily(
            utcOffset = timezone,
            today = localDay(dt, timezone),
            currentTemperature = main.temperature
        )
    )
}

private fun ForecastEntry.toHourly() = HourlyForecast(
    time = dt,
    temperature = main.temperature,
    condition = weather.firstOrNull().condition(),
    isNight = weather.firstOrNull().isNight(),
    rainChance = rainChance()
)

private fun List<ForecastEntry>.toDaily(
    utcOffset: Int,
    today: Long,
    currentTemperature: Double
): List<DailyForecast> = groupBy { localDay(it.dt, utcOffset) }
    .toSortedMap()
    .entries
    .take(DAYS)
    .map { (day, entries) ->
        val temperatures = entries.map { it.main.temperature } +
            listOfNotNull(currentTemperature.takeIf { day == today })
        // The weather closest to midday says the most about the day.
        val midday = entries.minBy { abs((it.dt + utcOffset).mod(SECONDS_PER_DAY) - NOON) }
        DailyForecast(
            time = midday.dt,
            low = temperatures.min(),
            high = temperatures.max(),
            condition = midday.weather.firstOrNull().condition(),
            rainChance = entries.maxOf { it.rainChance() }
        )
    }

private fun localDay(time: Long, utcOffset: Int) = (time + utcOffset).floorDiv(SECONDS_PER_DAY)

private fun ForecastEntry.rainChance() = (rainProbability * 100).roundToInt()

private fun Weather?.isNight() = this?.icon?.endsWith("n") == true

/** Condition codes: https://openweathermap.org/weather-conditions */
private fun Weather?.condition(): Condition = when (this?.id) {
    in 200..299 -> Condition.Thunderstorm
    in 300..599 -> Condition.Rain
    in 600..699 -> Condition.Snow
    in 700..799 -> Condition.Mist
    800 -> Condition.Clear
    else -> Condition.Clouds
}
