package com.velaphi.weathertoday

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.velaphi.weathertoday.ui.WeatherRoute
import com.velaphi.weathertoday.ui.theme.WeatherTodayTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The ground behind the navigation bar is always dark. WeatherScreen adapts the status bar.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            WeatherTodayTheme {
                WeatherRoute()
            }
        }
    }
}
