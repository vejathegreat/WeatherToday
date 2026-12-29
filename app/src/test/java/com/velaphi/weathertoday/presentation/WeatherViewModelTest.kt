package com.velaphi.weathertoday.presentation

import app.cash.turbine.test
import com.velaphi.weathertoday.FakeLocation
import com.velaphi.weathertoday.FakeRepository
import com.velaphi.weathertoday.FakeStore
import com.velaphi.weathertoday.capeTown
import com.velaphi.weathertoday.domain.model.TemperatureUnit
import com.velaphi.weathertoday.domain.model.WeatherError
import com.velaphi.weathertoday.domain.model.WeatherException
import com.velaphi.weathertoday.domain.repository.SavedWeather
import com.velaphi.weathertoday.domain.usecase.GetWeatherUseCase
import com.velaphi.weathertoday.report
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WeatherViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeRepository()
    private val store = FakeStore()
    private val location = FakeLocation()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = WeatherViewModel(
        GetWeatherUseCase(repository, location, store), repository, store, location
    )

    private fun fail(error: WeatherError): Nothing = throw WeatherException(error)

    @Test
    fun `starts loading, then shows and saves the weather here`() = runTest(dispatcher) {
        val viewModel = viewModel()
        assertEquals(WeatherUiState(isLoading = true), viewModel.state.value)

        advanceUntilIdle()

        assertEquals(WeatherUiState(report = report(), isLoading = false), viewModel.state.value)
        assertEquals(listOf(location.location), repository.requestedCoordinates)
        assertEquals(report(), store.saved.report)
    }

    @Test
    fun `without permission it asks for it and loads nothing`() = runTest(dispatcher) {
        location.granted = false
        val viewModel = viewModel()

        viewModel.effects.test {
            assertEquals(WeatherEffect.RequestLocationPermission, awaitItem())
        }
        assertEquals(WeatherError.PermissionRequired, viewModel.state.value.error)
        assertFalse(viewModel.state.value.isLoading)
        assertTrue(repository.requestedCoordinates.isEmpty())
    }

    @Test
    fun `granting permission loads the weather`() = runTest(dispatcher) {
        location.granted = false
        val viewModel = viewModel()
        advanceUntilIdle()

        location.granted = true
        viewModel.onIntent(WeatherIntent.PermissionResult(granted = true, canAskAgain = true))
        advanceUntilIdle()

        assertEquals(report(), viewModel.state.value.report)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun `blocked permission opens settings and is picked up on return`() = runTest(dispatcher) {
        location.granted = false
        val viewModel = viewModel()
        viewModel.effects.test {
            awaitItem()
            viewModel.onIntent(WeatherIntent.PermissionResult(granted = false, canAskAgain = false))
            viewModel.onIntent(WeatherIntent.AllowLocation)
            assertEquals(WeatherEffect.OpenAppSettings, awaitItem())
        }

        location.granted = true
        viewModel.onIntent(WeatherIntent.ScreenResumed)
        advanceUntilIdle()

        assertEquals(report(), viewModel.state.value.report)
        assertFalse(viewModel.state.value.isPermissionBlocked)
    }

    @Test
    fun `resuming does not reload weather that is already there`() = runTest(dispatcher) {
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.onIntent(WeatherIntent.ScreenResumed)
        advanceUntilIdle()
        assertEquals(1, repository.requestedCoordinates.size)
    }

    @Test
    fun `a saved city needs no permission`() = runTest(dispatcher) {
        location.granted = false
        store.saved = SavedWeather(city = capeTown)
        val viewModel = viewModel()
        advanceUntilIdle()
        assertEquals("Cape Town", viewModel.state.value.report?.placeName)
    }

    @Test
    fun `offline keeps showing the saved weather`() = runTest(dispatcher) {
        store.saved = SavedWeather(report = report(temperature = 12.0))
        repository.weather = { fail(WeatherError.Offline) }
        val viewModel = viewModel()
        advanceUntilIdle()

        assertEquals(12.0, viewModel.state.value.report!!.current.temperature, 0.0)
        assertEquals(WeatherError.Offline, viewModel.state.value.error)
    }

    @Test
    fun `saved weather of another place is not shown`() = runTest(dispatcher) {
        store.saved = SavedWeather(city = capeTown, report = report(city = null))
        repository.weather = { fail(WeatherError.Offline) }
        val viewModel = viewModel()
        advanceUntilIdle()
        assertNull(viewModel.state.value.report)
    }

    @Test
    fun `an unknown position is reported and refresh recovers`() = runTest(dispatcher) {
        val position = location.location
        location.location = null
        val viewModel = viewModel()
        advanceUntilIdle()
        assertEquals(WeatherError.LocationUnavailable, viewModel.state.value.error)

        location.location = position
        viewModel.onIntent(WeatherIntent.Refresh)
        advanceUntilIdle()
        assertNull(viewModel.state.value.error)
        assertEquals(report(), viewModel.state.value.report)
    }

    @Test
    fun `selecting a city replaces a load that is still running`() = runTest(dispatcher) {
        repository.weather = { city -> if (city == null) awaitCancellation() else report(city) }
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.onIntent(WeatherIntent.OpenSearch)
        viewModel.onIntent(WeatherIntent.SelectCity(capeTown))
        assertTrue(viewModel.state.value.isLoading)
        advanceUntilIdle()

        assertEquals(
            WeatherUiState(city = capeTown, report = report(capeTown), isLoading = false),
            viewModel.state.value
        )
        assertEquals(capeTown, store.saved.city)
    }

    @Test
    fun `the unit is changed and saved`() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.onIntent(WeatherIntent.ChangeUnit(TemperatureUnit.Fahrenheit))
        advanceUntilIdle()
        assertEquals(TemperatureUnit.Fahrenheit, store.saved.unit)
        assertEquals(TemperatureUnit.Fahrenheit, viewModel.state.value.unit)
    }

    @Test
    fun `search waits for typing to stop`() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.onIntent(WeatherIntent.OpenSearch)
        listOf("C", "Ca", "Cape").forEach {
            viewModel.onIntent(WeatherIntent.ChangeQuery(it))
            advanceTimeBy(100)
        }
        advanceUntilIdle()

        assertEquals(listOf("Cape"), repository.queries)
        assertEquals(listOf(capeTown), viewModel.state.value.search?.results)
    }

    @Test
    fun `a failed search can be retried`() = runTest(dispatcher) {
        repository.cities = { fail(WeatherError.Offline) }
        val viewModel = viewModel()
        viewModel.onIntent(WeatherIntent.OpenSearch)
        viewModel.onIntent(WeatherIntent.ChangeQuery("Cape"))
        advanceUntilIdle()
        assertEquals(WeatherError.Offline, viewModel.state.value.search?.error)

        repository.cities = { listOf(capeTown) }
        viewModel.onIntent(WeatherIntent.RetrySearch)
        advanceUntilIdle()
        assertEquals(listOf(capeTown), viewModel.state.value.search?.results)
        assertNull(viewModel.state.value.search?.error)
    }
}
