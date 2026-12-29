package com.velaphi.weathertoday.presentation

import com.velaphi.weathertoday.domain.model.City
import com.velaphi.weathertoday.domain.model.TemperatureUnit
import com.velaphi.weathertoday.domain.model.WeatherError
import com.velaphi.weathertoday.domain.model.WeatherReport

/** Everything the UI needs to draw itself. */
data class WeatherUiState(
    /** The chosen city, or null to follow the device's location. */
    val city: City? = null,
    val unit: TemperatureUnit = TemperatureUnit.Celsius,
    val report: WeatherReport? = null,
    val isLoading: Boolean = true,
    /** May be set together with [report], which is then the last weather that did load. */
    val error: WeatherError? = null,
    /** Android no longer shows the permission dialog, so only the settings app can grant it. */
    val isPermissionBlocked: Boolean = false,
    /** Null while search is closed. */
    val search: SearchState? = null
)

data class SearchState(
    val query: String = "",
    val isSearching: Boolean = false,
    /** Null until a search has finished. */
    val results: List<City>? = null,
    val error: WeatherError? = null
)

/** What the user, or the system on their behalf, did. */
sealed interface WeatherIntent {
    data object Refresh : WeatherIntent
    data object ScreenResumed : WeatherIntent
    data object AllowLocation : WeatherIntent
    data class PermissionResult(val granted: Boolean, val canAskAgain: Boolean) : WeatherIntent
    data class ChangeUnit(val unit: TemperatureUnit) : WeatherIntent
    data object OpenSearch : WeatherIntent
    data object CloseSearch : WeatherIntent
    data class ChangeQuery(val query: String) : WeatherIntent
    data object RetrySearch : WeatherIntent

    /** Shows [city], or the device's location when it is null. */
    data class SelectCity(val city: City?) : WeatherIntent
}

/** Things that happen once and are not part of the state. */
sealed interface WeatherEffect {
    data object RequestLocationPermission : WeatherEffect
    data object OpenAppSettings : WeatherEffect
}
