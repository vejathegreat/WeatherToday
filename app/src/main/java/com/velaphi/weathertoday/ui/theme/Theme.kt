package com.velaphi.weathertoday.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable


/** One scheme for light and dark mode: the sky sets the mood, and its text is always white. */
private val ColorScheme = darkColorScheme(
    primary = Marigold,
    onPrimary = NightBlue,
    secondary = Marigold,
    onSecondary = NightBlue,
    background = NightBlue,
    onBackground = Paper,
    surface = DeepBlue,
    onSurface = Paper,
    onSurfaceVariant = Paper.copy(alpha = 0.8f)
)

@Composable
fun WeatherTodayTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = ColorScheme, typography = Typography, content = content)
}
