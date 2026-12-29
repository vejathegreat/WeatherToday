package com.velaphi.weathertoday.presentation

import com.velaphi.weathertoday.domain.model.City
import com.velaphi.weathertoday.domain.model.TemperatureUnit
import com.velaphi.weathertoday.domain.model.WeatherError
import com.velaphi.weathertoday.domain.model.WeatherReport
import com.velaphi.weathertoday.domain.repository.SavedWeather

/** Facts that change the state. Only [reduce] turns them into a new one. */
internal sealed interface WeatherChange {
    data class Restored(val saved: SavedWeather) : WeatherChange
    data object LoadStarted : WeatherChange
    data class Loaded(val report: WeatherReport) : WeatherChange
    data class LoadFailed(val error: WeatherError) : WeatherChange
    data class PermissionDenied(val canAskAgain: Boolean) : WeatherChange
    data class UnitChanged(val unit: TemperatureUnit) : WeatherChange
    data class CityChanged(val city: City?) : WeatherChange
    data object SearchOpened : WeatherChange
    data object SearchClosed : WeatherChange
    data class QueryChanged(val query: String, val willSearch: Boolean) : WeatherChange
    data class SearchLoaded(val results: List<City>) : WeatherChange
    data class SearchFailed(val error: WeatherError) : WeatherChange
}

internal fun WeatherUiState.reduce(change: WeatherChange): WeatherUiState = when (change) {
    is WeatherChange.Restored -> copy(
        city = change.saved.city,
        unit = change.saved.unit,
        // The saved report can belong to the place that was selected before.
        report = change.saved.report?.takeIf { it.city == change.saved.city }
    )

    WeatherChange.LoadStarted -> copy(isLoading = true, error = null)
    is WeatherChange.Loaded -> copy(
        report = change.report,
        isLoading = false,
        error = null,
        isPermissionBlocked = false
    )

    is WeatherChange.LoadFailed -> copy(isLoading = false, error = change.error)
    is WeatherChange.PermissionDenied -> copy(
        isLoading = false,
        error = WeatherError.PermissionRequired,
        isPermissionBlocked = !change.canAskAgain
    )

    is WeatherChange.UnitChanged -> copy(unit = change.unit)
    is WeatherChange.CityChanged -> copy(
        city = change.city,
        report = report?.takeIf { it.city == change.city },
        search = null
    )

    WeatherChange.SearchOpened -> copy(search = SearchState())
    WeatherChange.SearchClosed -> copy(search = null)
    is WeatherChange.QueryChanged -> copy(
        search = search?.copy(
            query = change.query,
            isSearching = change.willSearch,
            results = search.results.takeIf { change.willSearch },
            error = null
        )
    )

    is WeatherChange.SearchLoaded -> copy(
        search = search?.copy(isSearching = false, results = change.results, error = null)
    )

    is WeatherChange.SearchFailed -> copy(
        search = search?.copy(isSearching = false, results = null, error = change.error)
    )
}
