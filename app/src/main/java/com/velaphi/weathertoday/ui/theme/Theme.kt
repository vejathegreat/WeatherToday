package com.velaphi.weathertoday.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** One scheme for light and dark mode: the sky sets the mood, and its text is always white. */
private val ColorScheme = darkColorScheme(
    primary = SkyBlue,
    onPrimary = NightBlue,
    secondary = SunYellow,
    onSecondary = NightBlue,
    background = NightBlue,
    onBackground = Color.White,
    surface = DeepBlue,
    onSurface = Color.White,
    onSurfaceVariant = Color.White.copy(alpha = 0.8f)
)

@Composable
fun WeatherTodayTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = ColorScheme, typography = Typography, content = content)
}
