package com.velaphi.weathertoday.ui

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import com.velaphi.weathertoday.R
import com.velaphi.weathertoday.domain.model.Condition
import com.velaphi.weathertoday.ui.theme.NightBlue
import com.velaphi.weathertoday.ui.theme.RainBlue
import com.velaphi.weathertoday.ui.theme.SunYellow

/** Top and bottom of the sky. All are dark enough for white text. */
fun skyColors(condition: Condition, isNight: Boolean): Pair<Color, Color> {
    if (condition == Condition.Clear && isNight) return NightBlue to Color(0xFF2A2F5E)
    val (top, bottom) = when (condition) {
        Condition.Clear -> Color(0xFF0F4C8A) to Color(0xFF2E77AE)
        Condition.Clouds -> Color(0xFF3E5368) to Color(0xFF5A7084)
        Condition.Rain -> Color(0xFF22384C) to Color(0xFF43617A)
        Condition.Thunderstorm -> Color(0xFF1E1B33) to Color(0xFF443E66)
        Condition.Snow -> Color(0xFF3F6186) to Color(0xFF587592)
        Condition.Mist -> Color(0xFF4A5560) to Color(0xFF66727C)
    }
    return if (isNight) lerp(top, NightBlue, 0.55f) to lerp(bottom, NightBlue, 0.55f) else top to bottom
}

fun Condition.icon(isNight: Boolean = false): ImageVector = when (this) {
    Condition.Clear -> if (isNight) Icons.Rounded.Bedtime else Icons.Rounded.WbSunny
    Condition.Clouds -> Icons.Rounded.Cloud
    Condition.Rain -> Icons.Rounded.WaterDrop
    Condition.Thunderstorm -> Icons.Rounded.Thunderstorm
    Condition.Snow -> Icons.Rounded.AcUnit
    Condition.Mist -> MistIcon
}

fun Condition.tint(isNight: Boolean = false): Color = when (this) {
    Condition.Clear -> if (isNight) Color.White else SunYellow
    Condition.Rain -> RainBlue
    Condition.Thunderstorm -> SunYellow
    else -> Color.White
}

@StringRes
fun Condition.label(): Int = when (this) {
    Condition.Clear -> R.string.condition_clear
    Condition.Clouds -> R.string.condition_clouds
    Condition.Rain -> R.string.condition_rain
    Condition.Thunderstorm -> R.string.condition_thunderstorm
    Condition.Snow -> R.string.condition_snow
    Condition.Mist -> R.string.condition_mist
}
