package com.velaphi.weathertoday.ui

import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.Density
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
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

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
        compose.onNodeWithText("Warm and sunny.").assertIsDisplayed()
        compose.onNodeWithText("Today").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("05:15 – 19:05").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("1015 hPa").performScrollTo().assertIsDisplayed()
        screenshot("weather-bottom")
    }

    @Test
    fun slidingAlongTheHillsLooksAhead() {
        show("look-ahead-before", WeatherUiState(report = report, isLoading = false))
        val hills = compose.onNodeWithContentDescription("Next 24 hours").performScrollTo()
        hills.performTouchInput { swipe(Offset(centerX / 4, height * 0.6f), Offset(centerX, height * 0.6f)) }
        compose.onNode(hasText("Today 22:", substring = true) and hasText("0% chance of rain", substring = true))
            .assertIsDisplayed()
        compose.onNodeWithText("and clear.", substring = true).assertIsDisplayed()
        screenshot("look-ahead")
        compose.onNodeWithText("Back to now").performClick()
        compose.onNodeWithText("Slide along the hills to look ahead").assertIsDisplayed()
    }

    @Test
    fun screenReadersCanLookAhead() {
        show("screen-reader", WeatherUiState(report = report, isLoading = false))
        compose.onNodeWithContentDescription("Next 24 hours")
            .performSemanticsAction(SemanticsActions.SetProgress) { it(1f) }
        compose.onNode(hasStateDescription("Tomorrow 09:00: 18°, Rain, 70% chance of rain")).assertExists()
        compose.onNodeWithText("Mild and wet.").assertIsDisplayed()
    }

    @Test
    fun choosingADayExplainsIt() {
        show("day", WeatherUiState(report = report, isLoading = false))
        compose.onNodeWithText("Sat").performScrollTo().performClick()
        compose.onNodeWithText("Saturday: Warm and wet.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Take an umbrella.").assertExists()
    }

    @Test
    fun everyConditionCanBeDrawn() {
        var state by mutableStateOf(WeatherUiState(report = report, isLoading = false))
        compose.setContent { WeatherTodayTheme { WeatherScreen(state) {} } }
        for (condition in Condition.entries) for (night in listOf(false, true)) {
            val now = if (night) NOON + 36_000 else NOON
            state = state.copy(
                report = report.copy(
                    fetchedAt = now,
                    current = report.current.copy(condition = condition, isNight = night, description = ""),
                    hourly = report.hourly.map { it.copy(time = it.time + now - NOON) }
                )
            )
            compose.waitForIdle()
            screenshot("scene-$condition-${if (night) "night" else "day"}")
        }
    }

    @Test
    fun veryLargeTextStillFits() {
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 2f)) {
                WeatherTodayTheme {
                    WeatherScreen(WeatherUiState(report = report, isLoading = false)) {}
                }
            }
        }
        screenshot("large-text")
        compose.onNodeWithText("The days ahead").performScrollTo().assertIsDisplayed()
        screenshot("large-text-days")
        compose.onNodeWithText("1015 hPa").performScrollTo().assertIsDisplayed()
        screenshot("large-text-bottom")
    }

    @Test
    fun worksWithoutAForecast() {
        val bare = report.copy(hourly = emptyList(), daily = emptyList())
        show("no-forecast", WeatherUiState(report = bare, isLoading = false))
        compose.onNodeWithText("Warm and sunny.").assertIsDisplayed()
        compose.onNodeWithText("Slide along the hills to look ahead").assertDoesNotExist()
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
