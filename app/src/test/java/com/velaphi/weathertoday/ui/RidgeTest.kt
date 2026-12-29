package com.velaphi.weathertoday.ui

import com.velaphi.weathertoday.domain.model.*
import com.velaphi.weathertoday.ui.landscape.*
import org.junit.Assert.*
import org.junit.Test

private const val NOON = 1_767_261_600L
private const val HOUR = 3600L

class RidgeTest {
    private fun report(
        temperatures: List<Double>,
        now: Double = 22.0,
        sunrise: Long = NOON - 6 * HOUR,
        sunset: Long = NOON + 6 * HOUR
    ) = WeatherReport(
        null, "Soweto", 7200, NOON,
        CurrentWeather(now, now, "", Condition.Clear, false, 40, 1015, 2.0, null, sunrise, sunset),
        temperatures.mapIndexed { i, t ->
            HourlyForecast(NOON + (i + 1) * 3 * HOUR, t, Condition.Rain, i in 1..4, i * 10)
        },
        emptyList()
    )

    @Test
    fun `passes through now and every forecast`() {
        val ridge = Ridge(report(listOf(24.0, 18.0, 15.0, 21.0)))
        listOf(22.0, 24.0, 18.0, 15.0, 21.0).forEachIndexed { i, t ->
            assertEquals(t, ridge.momentAt(i / 4f).temperature, 0.01)
        }
    }

    @Test
    fun `never leaves the range of its neighbours`() {
        val ridge = Ridge(report(listOf(22.0, 5.0, 5.0, 30.0)))
        (0..100).forEach { assertTrue(ridge.momentAt(it / 100f).temperature in 4.99..30.01) }
        assertEquals(5.0, ridge.momentAt(0.6f).temperature, 0.01)
    }

    @Test
    fun `a steady day looks flat and a changing day uses the full height`() {
        assertEquals(0.5f, Ridge(report(listOf(22.0, 22.0))).heightAt(0.7f), 0.01f)
        val changing = Ridge(report(listOf(32.0, 12.0)))
        assertEquals(1f, changing.heightAt(0.5f), 0.01f)
        assertEquals(0f, changing.heightAt(1f), 0.01f)
    }

    @Test
    fun `the warmest and coldest times are always labelled`() {
        val ridge = Ridge(report(listOf(26.0, 38.0, 32.0, 29.0, 25.0, 19.0, 21.0, 23.0)))
        val labelled = ridge.landmarks(0.18f)
        assertEquals(22.0, labelled.first().temperature, 0.0)
        assertTrue(labelled.map { it.temperature }.containsAll(listOf(38.0, 19.0)))
        labelled.zipWithNext { a, b -> assertTrue(ridge.fractionOf(b) - ridge.fractionOf(a) > 0.17f) }
        assertEquals(1, Ridge(report(emptyList())).landmarks(0.18f).size)
    }

    @Test
    fun `works without a forecast`() {
        val ridge = Ridge(report(emptyList()))
        assertFalse(ridge.canLookAhead)
        assertEquals(22.0, ridge.momentAt(1f).temperature, 0.0)
        assertEquals(NOON, ridge.momentAt(1f).time)
    }

    @Test
    fun `ignores forecasts that have already passed`() {
        val old = report(listOf(20.0, 18.0))
        val ridge = Ridge(old.copy(hourly = listOf(old.hourly[0].copy(time = NOON - HOUR), old.hourly[1])))
        assertEquals(2, ridge.points.size)
    }

    @Test
    fun `the sun and moon follow the time of day`() {
        val ridge = Ridge(report(List(8) { 20.0 }))
        val noon = ridge.momentAt(0f)
        assertFalse(noon.isNight)
        assertEquals(0.5f, noon.skyProgress, 0.01f)
        val midnight = ridge.momentAt(0.5f)
        assertTrue(midnight.isNight)
        assertEquals(0.5f, midnight.skyProgress, 0.01f)
        assertFalse("the next day", ridge.momentAt(1f).isNight)
        assertTrue("at sunset", ridge.momentAt(0.25f).isGolden)
        assertFalse(noon.isGolden)
    }

    @Test
    fun `polar days without a sunrise use the service's day and night`() {
        val moment = Ridge(report(listOf(20.0, 20.0), sunrise = 0, sunset = 0)).momentAt(1f)
        assertTrue(moment.isNight)
        assertFalse(moment.isGolden)
    }
}
