package com.velaphi.weathertoday.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.velaphi.weathertoday.domain.model.City
import com.velaphi.weathertoday.domain.model.TemperatureUnit
import com.velaphi.weathertoday.domain.model.WeatherError
import com.velaphi.weathertoday.domain.model.WeatherException
import com.velaphi.weathertoday.domain.repository.LocationProvider
import com.velaphi.weathertoday.domain.repository.WeatherRepository
import com.velaphi.weathertoday.domain.repository.WeatherStore
import com.velaphi.weathertoday.domain.usecase.GetWeatherUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val SEARCH_DELAY_MS = 350L
private const val MIN_QUERY_LENGTH = 2

class WeatherViewModel(
    private val getWeather: GetWeatherUseCase,
    private val repository: WeatherRepository,
    private val store: WeatherStore,
    private val locationProvider: LocationProvider
) : ViewModel() {

    private val _state = MutableStateFlow(WeatherUiState())
    val state: StateFlow<WeatherUiState> = _state.asStateFlow()

    private val _effects = Channel<WeatherEffect>(Channel.BUFFERED)
    val effects: Flow<WeatherEffect> = _effects.receiveAsFlow()

    private val restoreJob = viewModelScope.launch {
        apply(WeatherChange.Restored(store.read()))
    }
    private var loadJob: Job? = null
    private var searchJob: Job? = null

    init {
        loadJob = viewModelScope.launch {
            restoreJob.join()
            if (needsPermission()) {
                apply(WeatherChange.LoadFailed(WeatherError.PermissionRequired))
                _effects.send(WeatherEffect.RequestLocationPermission)
            } else {
                load()
            }
        }
    }

    fun onIntent(intent: WeatherIntent) {
        if (restoreJob.isCompleted) {
            handle(intent)
        } else {
            // Handled any earlier, its result would be overwritten by the saved state.
            viewModelScope.launch {
                restoreJob.join()
                handle(intent)
            }
        }
    }

    private fun handle(intent: WeatherIntent) {
        when (intent) {
            WeatherIntent.Refresh -> startLoad()
            WeatherIntent.ScreenResumed -> onResumed()
            WeatherIntent.AllowLocation -> allowLocation()
            is WeatherIntent.PermissionResult -> onPermissionResult(intent)
            is WeatherIntent.ChangeUnit -> changeUnit(intent.unit)
            WeatherIntent.OpenSearch -> apply(WeatherChange.SearchOpened)
            WeatherIntent.CloseSearch -> {
                searchJob?.cancel()
                apply(WeatherChange.SearchClosed)
            }
            is WeatherIntent.ChangeQuery -> search(intent.query, SEARCH_DELAY_MS)
            WeatherIntent.RetrySearch -> _state.value.search?.let { search(it.query, 0) }
            is WeatherIntent.SelectCity -> selectCity(intent.city)
        }
    }

    private fun startLoad() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch { load() }
    }

    private suspend fun load() {
        apply(WeatherChange.LoadStarted)
        try {
            apply(WeatherChange.Loaded(getWeather(_state.value.city)))
        } catch (e: WeatherException) {
            apply(WeatherChange.LoadFailed(e.error))
        }
    }

    /** Picks up a permission that was granted in the settings app. */
    private fun onResumed() {
        val waitingForPermission = _state.value.error == WeatherError.PermissionRequired
        if (waitingForPermission && !needsPermission()) startLoad()
    }

    private fun allowLocation() {
        _effects.trySend(
            if (_state.value.isPermissionBlocked) {
                WeatherEffect.OpenAppSettings
            } else {
                WeatherEffect.RequestLocationPermission
            }
        )
    }

    private fun onPermissionResult(result: WeatherIntent.PermissionResult) {
        when {
            result.granted -> startLoad()
            // The user may have picked a city while the dialog was on its way.
            _state.value.city == null -> apply(WeatherChange.PermissionDenied(result.canAskAgain))
        }
    }

    private fun changeUnit(unit: TemperatureUnit) {
        apply(WeatherChange.UnitChanged(unit))
        viewModelScope.launch { store.saveUnit(unit) }
    }

    private fun selectCity(city: City?) {
        searchJob?.cancel()
        loadJob?.cancel()
        apply(WeatherChange.CityChanged(city))
        viewModelScope.launch { store.saveCity(city) }
        if (needsPermission()) {
            apply(WeatherChange.LoadFailed(WeatherError.PermissionRequired))
            allowLocation()
        } else {
            startLoad()
        }
    }

    private fun search(query: String, delayMs: Long) {
        searchJob?.cancel()
        val term = query.trim()
        val willSearch = term.length >= MIN_QUERY_LENGTH
        apply(WeatherChange.QueryChanged(query, willSearch))
        if (!willSearch) return
        searchJob = viewModelScope.launch {
            delay(delayMs)
            try {
                apply(WeatherChange.SearchLoaded(repository.searchCities(term)))
            } catch (e: WeatherException) {
                apply(WeatherChange.SearchFailed(e.error))
            }
        }
    }

    private fun needsPermission() = _state.value.city == null && !locationProvider.hasPermission()

    private fun apply(change: WeatherChange) = _state.update { it.reduce(change) }
}
