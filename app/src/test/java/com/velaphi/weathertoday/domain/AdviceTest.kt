package com.velaphi.weathertoday.domain

import com.velaphi.weathertoday.domain.model.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val NOW = 1_767_261_600L

class AdviceTest {
    private fun report(
        feelsLike: Double = 24.0,
        condition: Condition = Condition.Clear,
        wind: Double = 2.0,
        hourly: List<HourlyForecast> = emptyList()
    ) = WeatherReport(
        null, "Soweto", 7200, NOW,
        CurrentWeather(
            feelsLike, feelsLike, "", condition, false, 40, 1015, wind, 10_000, NOW - 20_000, NOW + 20_000
        ),
        hourly, emptyList()
    )

    private fun hour(hours: Int, rainChance: Int, condition: Condition = Condition.Rain) =
        HourlyForecast(NOW + hours * 3600, 20.0, condition, false, rainChance)

    @Test
    fun `feel changes exactly at its limits`() {
        val expected = listOf(
            -0.1 to Feel.Freezing, 0.0 to Feel.Cold, 9.9 to Feel.Cold, 10.0 to Feel.Cool,
            17.0 to Feel.Mild, 22.0 to Feel.Warm, 28.9 to Feel.Warm, 29.0 to Feel.Hot
        )
        expected.forEach { (degrees, feel) -> assertEquals("$degrees", feel, feel(degrees)) }
    }

    @Test
    fun `a warm windy day needs a light layer`() =
        assertEquals(Advice(Feel.Warm, Note.Windy, Tip.LightLayer), report(wind = 8.3).advice())

    @Test
    fun `a calm warm day needs nothing`() =
        assertEquals(Advice(Feel.Warm, Note.Sunny, Tip.ShortSleeves), report().advice())

    @Test
    fun `an umbrella is no use in strong wind`() {
        assertEquals(Tip.Umbrella, report(condition = Condition.Rain).advice().tip)
        assertEquals(Tip.Raincoat, report(condition = Condition.Rain, wind = 9.0).advice().tip)
    }

    @Test
    fun `cold rain still calls for a warm coat`() =
        assertEquals(Tip.WarmRaincoat, report(5.0, Condition.Rain).advice().tip)

    @Test
    fun `freezing matters more than mist`() {
        assertEquals(Tip.WrapUp, report(-52.0, Condition.Mist).advice().tip)
        assertEquals(Tip.TakeCareOnRoads, report(8.0, Condition.Mist).advice().tip)
    }

    @Test
    fun `storms matter more than anything else`() =
        assertEquals(
            Advice(Feel.Hot, Note.Stormy, Tip.StayInside),
            report(35.0, Condition.Thunderstorm, 12.0).advice()
        )

    @Test
    fun `likely rain within twelve hours is announced`() {
        assertEquals(NOW + 6 * 3600, report(hourly = listOf(hour(3, 20), hour(6, 60))).advice().rainAt)
        assertNull(report(hourly = listOf(hour(3, 40), hour(15, 90))).advice().rainAt)
        assertNull("already raining", report(condition = Condition.Rain, hourly = listOf(hour(3, 90))).advice().rainAt)
        assertNull("snow", report(-3.0, hourly = listOf(hour(3, 90, Condition.Snow))).advice().rainAt)
    }

    @Test
    fun `a day with likely rain needs an umbrella`() {
        fun day(condition: Condition, chance: Int) = DailyForecast(NOW, 18.0, 23.0, condition, chance)
        assertEquals(Advice(Feel.Warm, Note.Wet, Tip.Umbrella), day(Condition.Rain, 57).advice())
        assertEquals(Tip.Umbrella, day(Condition.Clouds, 55).advice().tip)
        assertEquals(Tip.ShortSleeves, day(Condition.Clouds, 38).advice().tip)
    }
}
