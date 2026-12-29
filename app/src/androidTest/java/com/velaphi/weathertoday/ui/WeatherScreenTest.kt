package com.velaphi.weathertoday.ui

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import com.velaphi.weathertoday.domain.model.City
import com.velaphi.weathertoday.domain.model.Condition
import com.velaphi.weathertoday.domain.model.Coordinates
import com.velaphi.weathertoday.domain.model.CurrentWeather
import com.velaphi.weathertoday.domain.model.DailyForecast
import com.velaphi.weathertoday.domain.model.HourlyForecast
import com.velaphi.weathertoday.domain.model.TemperatureUnit
import com.velaphi.weathertoday.domain.model.WeatherError
import com.velaphi.weathertoday.domain.model.WeatherReport
import com.velaphi.weathertoday.presentation.SearchState
import com.velaphi.weathertoday.presentation.WeatherIntent
import com.velaphi.weathertoday.presentation.WeatherUiState
import com.velaphi.weathertoday.ui.theme.WeatherTodayTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.File

private const val NOON = 1_767_261_600L // Thursday 1 January 2026, 12:00 in South Africa

class WeatherScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val intents = mutableListOf<WeatherIntent>()

    private val report = WeatherReport(
        city = null,
        placeName = "Soweto",
        utcOffsetSeconds = 7200,
        fetchedAt = NOON,
        current = CurrentWeather(
            24.6, 25.2, "Clear sky", Condition.Clear, false, 38, 1015, 4.2, 10_000,
            NOON - 24_300, NOON + 25_500
        ),
        hourly = List(8) {
            HourlyForecast(
                NOON + it * 10_800, 25.0 - it,
                if (it > 4) Condition.Rain else Condition.Clear, it in 3..5, if (it > 4) it * 10 else 0
            )
        },
        daily = List(5) {
            DailyForecast(
                NOON + it * 86_400, 14.0 + it, 24.0 + it, Condition.entries[it], it * 20
            )
        }
    )

    private fun show(name: String, state: WeatherUiState) {
        compose.setContent {
            WeatherTodayTheme { WeatherScreen(state) { intents += it } }
        }
        screenshot(name)
    }

    /** Saved in the app's files, to look at after a run. */
    private fun screenshot(name: String) {
        val folder = InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null)
        File(folder, "$name.png").outputStream().use {
            compose.onRoot().captureToImage().asAndroidBitmap()
                .compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test
    fun showsTheWeather() {
        show("weather", WeatherUiState(report = report, isLoading = false))
        compose.onNodeWithText("Soweto").assertIsDisplayed()
        compose.onNodeWithText("Feels like 25°").assertIsDisplayed()
        compose.onNodeWithText("Today").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Sunrise 05:15").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("1015 hPa").performScrollTo().assertIsDisplayed()
        screenshot("weather-bottom")
    }

    @Test
    fun usesTheChosenUnit() {
        val unit = TemperatureUnit.Fahrenheit
        show("fahrenheit", WeatherUiState(report = report, isLoading = false, unit = unit))
        compose.onNodeWithText("Feels like 77°").assertIsDisplayed()
        compose.onNodeWithText("9 mph").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Fahrenheit. Switch to Celsius").performClick()
        assertEquals(listOf(WeatherIntent.ChangeUnit(TemperatureUnit.Celsius)), intents)
    }

    @Test
    fun offlineKeepsTheWeatherAndOffersARetry() {
        val rain = report.copy(
            current = report.current.copy(condition = Condition.Rain, description = "Light rain")
        )
        show("offline", WeatherUiState(report = rain, isLoading = false, error = WeatherError.Offline))
        compose.onNodeWithText("Showing weather from Thu 12:00", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Light rain").assertIsDisplayed()
        compose.onNodeWithText("Try again", substring = true).performClick()
        assertEquals(listOf(WeatherIntent.Refresh), intents)
    }

    @Test
    fun missingPermissionCanBeGranted() {
        show(
            "permission",
            WeatherUiState(isLoading = false, error = WeatherError.PermissionRequired)
        )
        compose.onNodeWithText("Allow location").performClick()
        assertEquals(listOf(WeatherIntent.AllowLocation), intents)
    }

    @Test
    fun searchShowsAndSelectsCities() {
        val city = City("Cape Town", "Western Cape", "ZA", Coordinates(-33.9, 18.4))
        show("search", WeatherUiState(search = SearchState("Cape", results = listOf(city))))
        compose.onNodeWithText("Cape").performTextInput(" T")
        compose.onNodeWithText("Western Cape, ZA").performClick()
        assertEquals(WeatherIntent.SelectCity(city), intents.last())
    }
}
