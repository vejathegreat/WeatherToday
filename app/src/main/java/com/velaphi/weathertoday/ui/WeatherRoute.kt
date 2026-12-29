package com.velaphi.weathertoday.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.velaphi.weathertoday.presentation.WeatherEffect
import com.velaphi.weathertoday.presentation.WeatherIntent
import com.velaphi.weathertoday.presentation.WeatherViewModel
import org.koin.androidx.compose.koinViewModel

private val LOCATION_PERMISSIONS = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION
)

/** Connects [WeatherScreen] to the ViewModel and carries out its effects. */
@Composable
fun WeatherRoute(viewModel: WeatherViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val activity = LocalActivity.current

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        // An empty result means the dialog was interrupted, not refused.
        val canAskAgain = result.isEmpty() || activity?.canAskForLocation() == true
        viewModel.onIntent(WeatherIntent.PermissionResult(result.values.any { it }, canAskAgain))
    }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                WeatherEffect.RequestLocationPermission ->
                    permissionLauncher.launch(LOCATION_PERMISSIONS)
                WeatherEffect.OpenAppSettings -> activity?.openAppSettings()
            }
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onIntent(WeatherIntent.ScreenResumed)
    }

    WeatherScreen(state = state, onIntent = viewModel::onIntent)
}

private fun Activity.canAskForLocation() = LOCATION_PERMISSIONS.any {
    ActivityCompat.shouldShowRequestPermissionRationale(this, it)
}

private fun Activity.openAppSettings() = startActivity(
    Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", packageName, null)
    )
)
