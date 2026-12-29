package com.velaphi.weathertoday.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.velaphi.weathertoday.R
import com.velaphi.weathertoday.domain.model.Condition
import com.velaphi.weathertoday.domain.model.TemperatureUnit
import com.velaphi.weathertoday.domain.model.WeatherError
import com.velaphi.weathertoday.presentation.WeatherIntent
import com.velaphi.weathertoday.presentation.WeatherUiState
import com.velaphi.weathertoday.ui.landscape.Ridge
import com.velaphi.weathertoday.ui.landscape.animatedPalette
import com.velaphi.weathertoday.ui.landscape.paperHills
import com.velaphi.weathertoday.ui.landscape.paperPalette

@Composable
fun WeatherScreen(state: WeatherUiState, onIntent: (WeatherIntent) -> Unit) {
    if (state.search != null) {
        BackHandler { onIntent(WeatherIntent.CloseSearch) }
        SearchScreen(state.search, onIntent)
    } else {
        ForecastScreen(state, onIntent)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ForecastScreen(state: WeatherUiState, onIntent: (WeatherIntent) -> Unit) {
    val report = state.report
    val ridge = remember(report) { report?.let(::Ridge) }
    var lookAhead by rememberSaveable(report?.placeName, report?.fetchedAt) { mutableStateOf<Float?>(null) }
    val moment = remember(ridge, lookAhead) { ridge?.momentAt(lookAhead ?: 0f) }
    val palette = animatedPalette(
        paperPalette(
            condition = moment?.condition ?: Condition.Clear,
            isNight = moment?.isNight ?: true,
            isGolden = moment?.isGolden ?: false
        )
    )
    StatusBarIcons(isDark = palette.sky.luminance() > 0.4f)

    Scaffold(
        modifier = if (report == null) Modifier.paperHills(palette) else Modifier.background(palette.sky),
        containerColor = Color.Transparent,
        contentColor = palette.ink,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = report?.placeName ?: state.city?.name ?: stringResource(R.string.app_title),
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                },
                actions = {
                    UnitButton(state.unit, palette.ink, onIntent)
                    IconButton(onClick = { onIntent(WeatherIntent.OpenSearch) }) {
                        Icon(Icons.Rounded.Search, stringResource(R.string.search_city), Modifier.size(28.dp))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = palette.ink,
                    actionIconContentColor = palette.ink
                )
            )
        }
    ) { padding ->
        when {
            report != null && ridge != null && moment != null -> PullToRefreshBox(
                isRefreshing = state.isLoading,
                onRefresh = { onIntent(WeatherIntent.Refresh) },
                modifier = Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())
            ) {
                WeatherContent(
                    report = report,
                    ridge = ridge,
                    lookAhead = lookAhead,
                    moment = moment,
                    palette = palette,
                    unit = state.unit,
                    error = state.error,
                    onLookAhead = { lookAhead = it },
                    onErrorAction = { onIntent(state.error.action()) },
                    bottomPadding = padding.calculateBottomPadding()
                )
            }

            state.error != null -> ErrorContent(state, onIntent, Modifier.padding(padding))

            else -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                CircularProgressIndicator(color = palette.ink)
            }
        }
    }
}

/** Dark icons for a light sky, light icons for a dark one. */
@Composable
private fun StatusBarIcons(isDark: Boolean) {
    val window = LocalActivity.current?.window ?: return
    DisposableEffect(window, isDark) {
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        bars.isAppearanceLightStatusBars = isDark
        onDispose { bars.isAppearanceLightStatusBars = false }
    }
}

@Composable
private fun UnitButton(unit: TemperatureUnit, color: Color, onIntent: (WeatherIntent) -> Unit) {
    val isCelsius = unit == TemperatureUnit.Celsius
    val other = if (isCelsius) TemperatureUnit.Fahrenheit else TemperatureUnit.Celsius
    val description = stringResource(
        if (isCelsius) R.string.switch_to_fahrenheit else R.string.switch_to_celsius
    )
    TextButton(
        onClick = { onIntent(WeatherIntent.ChangeUnit(other)) },
        modifier = Modifier.semantics { contentDescription = description }
    ) {
        Text(
            text = if (isCelsius) "°C" else "°F",
            color = color,
            style = MaterialTheme.typography.titleLarge
        )
    }
}

@Composable
private fun ErrorContent(
    state: WeatherUiState,
    onIntent: (WeatherIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val error = state.error ?: return
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
    ) {
        Icon(error.icon(), contentDescription = null, modifier = Modifier.size(72.dp))
        Text(
            text = stringResource(error.title()),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(error.message()),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Button(onClick = { onIntent(error.action()) }) {
            Text(stringResource(error.actionLabel(state.isPermissionBlocked)))
        }
        TextButton(onClick = { onIntent(WeatherIntent.OpenSearch) }) {
            Text(stringResource(R.string.search_city))
        }
    }
}

private fun WeatherError?.action() =
    if (this == WeatherError.PermissionRequired) WeatherIntent.AllowLocation else WeatherIntent.Refresh

@StringRes
private fun WeatherError.actionLabel(isPermissionBlocked: Boolean) = when {
    this != WeatherError.PermissionRequired -> R.string.try_again
    isPermissionBlocked -> R.string.open_settings
    else -> R.string.allow_location
}

private fun WeatherError.icon(): ImageVector = when (this) {
    WeatherError.PermissionRequired, WeatherError.LocationUnavailable -> Icons.Rounded.LocationOff
    WeatherError.Offline -> Icons.Rounded.WifiOff
    WeatherError.InvalidApiKey -> Icons.Rounded.Key
    WeatherError.Service -> Icons.Rounded.CloudOff
}

@StringRes
fun WeatherError.title(): Int = when (this) {
    WeatherError.PermissionRequired -> R.string.error_permission_title
    WeatherError.LocationUnavailable -> R.string.error_location_title
    WeatherError.Offline -> R.string.error_offline_title
    WeatherError.InvalidApiKey -> R.string.error_key_title
    WeatherError.Service -> R.string.error_service_title
}

@StringRes
fun WeatherError.message(): Int = when (this) {
    WeatherError.PermissionRequired -> R.string.error_permission_message
    WeatherError.LocationUnavailable -> R.string.error_location_message
    WeatherError.Offline -> R.string.error_offline_message
    WeatherError.InvalidApiKey -> R.string.error_key_message
    WeatherError.Service -> R.string.error_service_message
}
