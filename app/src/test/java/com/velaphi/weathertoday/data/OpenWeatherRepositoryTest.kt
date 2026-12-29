package com.velaphi.weathertoday.data

import com.google.gson.Gson
import com.velaphi.weathertoday.capeTown
import com.velaphi.weathertoday.data.api.WeatherApi
import com.velaphi.weathertoday.data.model.ForecastResponse
import com.velaphi.weathertoday.data.model.WeatherResponse
import com.velaphi.weathertoday.data.repository.OpenWeatherRepository
import com.velaphi.weathertoday.domain.model.Condition
import com.velaphi.weathertoday.domain.model.WeatherError
import com.velaphi.weathertoday.domain.model.WeatherException
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

private const val MIDNIGHT = 1_767_225_600L // 2026-01-01T00:00Z
private const val HOUR = 3600L

class OpenWeatherRepositoryTest {

    private val api = mockk<WeatherApi>()
    private val repository = OpenWeatherRepository(api, "key") { 42 }

    private fun current(at: Long, temperature: Double) = Gson().fromJson(
        """{"coord":{"lon":18.4,"lat":-33.9},"weather":[{"id":800,"main":"Clear",
        "description":"clear sky","icon":"01n"}],"base":"stations","main":{"temp":$temperature,
        "feels_like":20,"temp_min":20,"temp_max":20,"pressure":1015,"humidity":40},
        "wind":{"speed":3.0,"deg":10},"clouds":{"all":0},"dt":$at,
        "sys":{"country":"ZA","sunrise":1,"sunset":2},"timezone":7200,"id":1,"name":"Gardens",
        "cod":200}""",
        WeatherResponse::class.java
    )

    /** Temperatures count up by one each entry; the entry at local noon (10:00Z) is a snow one. */
    private fun forecast(start: Long) = Gson().fromJson(
        (0 until 40).joinToString(",", """{"list":[""", "]}") { i ->
            val time = start + i * 3 * HOUR
            val id = if ((time + 7200) % 86_400 / HOUR in 11..13) 600 else 500
            """{"dt":$time,"main":{"temp":$i},"weather":[{"id":$id,"icon":"10d"}],"pop":0.256}"""
        },
        ForecastResponse::class.java
    )

    @Test
    fun `maps the current weather and splits days at local midnight`() = runTest {
        // 20:00Z is 22:00 in Cape Town, so only 21:00Z (23:00) still belongs to today.
        val now = MIDNIGHT + 20 * HOUR
        coEvery { api.getCurrentWeather(any(), any(), "key") } returns current(now, 25.0)
        coEvery { api.getForecast(any(), any(), "key") } returns forecast(now + HOUR)

        val report = repository.getWeather(capeTown.coordinates, capeTown)

        assertEquals("Cape Town", report.placeName)
        assertEquals("Clear sky", report.current.description)
        assertTrue(report.current.isNight)
        assertEquals(null, report.current.visibilityMeters)
        assertEquals(42, report.fetchedAt)
        assertEquals(8, report.hourly.size)
        assertEquals(26, report.hourly.first().rainChance)

        assertEquals(5, report.daily.size)
        val (today, tomorrow) = report.daily
        assertEquals(0.0 to 25.0, today.low to today.high)
        assertEquals(1.0 to 8.0, tomorrow.low to tomorrow.high)
        assertEquals(Condition.Snow, tomorrow.condition)
    }

    @Test
    fun `failures are told apart`() = runTest {
        val http = { code: Int -> HttpException(Response.error<Any>(code, "".toResponseBody())) }
        mapOf(
            http(401) to WeatherError.InvalidApiKey,
            http(503) to WeatherError.Service,
            IOException() to WeatherError.Offline
        ).forEach { (thrown, expected) ->
            coEvery { api.searchCities(any(), any()) } throws thrown
            assertEquals(expected, errorOf { repository.searchCities("Cape") })
        }
    }

    @Test
    fun `a missing key is reported without calling the service`() = runTest {
        val repository = OpenWeatherRepository(api, "")
        assertEquals(WeatherError.InvalidApiKey, errorOf { repository.searchCities("Cape") })
    }

    private suspend fun errorOf(block: suspend () -> Unit): WeatherError? {
        try {
            block()
        } catch (e: WeatherException) {
            return e.error
        }
        fail("Expected a WeatherException")
        return null
    }
}
