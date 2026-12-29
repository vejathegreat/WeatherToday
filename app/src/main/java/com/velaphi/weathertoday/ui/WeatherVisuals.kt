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
import androidx.compose.ui.graphics.vector.ImageVector
import com.velaphi.weathertoday.R
import com.velaphi.weathertoday.domain.model.Condition
import com.velaphi.weathertoday.domain.model.Feel
import com.velaphi.weathertoday.domain.model.HumidityLevel
import com.velaphi.weathertoday.domain.model.Note
import com.velaphi.weathertoday.domain.model.PressureLevel
import com.velaphi.weathertoday.domain.model.Tip
import com.velaphi.weathertoday.domain.model.VisibilityLevel
import com.velaphi.weathertoday.domain.model.WindLevel
import com.velaphi.weathertoday.ui.theme.Marigold
import com.velaphi.weathertoday.ui.theme.Paper
import com.velaphi.weathertoday.ui.theme.RainBlue

fun Condition.icon(isNight: Boolean = false): ImageVector = when (this) {
    Condition.Clear -> if (isNight) Icons.Rounded.Bedtime else Icons.Rounded.WbSunny
    Condition.Clouds -> Icons.Rounded.Cloud
    Condition.Rain -> Icons.Rounded.WaterDrop
    Condition.Thunderstorm -> Icons.Rounded.Thunderstorm
    Condition.Snow -> Icons.Rounded.AcUnit
    Condition.Mist -> MistIcon
}

fun Condition.tint(isNight: Boolean = false): Color = when (this) {
    Condition.Clear -> if (isNight) Paper else Marigold
    Condition.Rain -> RainBlue
    Condition.Thunderstorm -> Marigold
    else -> Paper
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

@StringRes
fun Feel.label(): Int = when (this) {
    Feel.Freezing -> R.string.feel_freezing
    Feel.Cold -> R.string.feel_cold
    Feel.Cool -> R.string.feel_cool
    Feel.Mild -> R.string.feel_mild
    Feel.Warm -> R.string.feel_warm
    Feel.Hot -> R.string.feel_hot
}

@StringRes
fun Note.label(): Int = when (this) {
    Note.Sunny -> R.string.note_sunny
    Note.Clear -> R.string.note_clear
    Note.Cloudy -> R.string.note_cloudy
    Note.Windy -> R.string.note_windy
    Note.Wet -> R.string.note_wet
    Note.Stormy -> R.string.note_stormy
    Note.Snowy -> R.string.note_snowy
    Note.Misty -> R.string.note_misty
}

@StringRes
fun Tip.label(): Int = when (this) {
    Tip.StayInside -> R.string.tip_stay_inside
    Tip.WrapUp -> R.string.tip_wrap_up
    Tip.WarmRaincoat -> R.string.tip_warm_raincoat
    Tip.Raincoat -> R.string.tip_raincoat
    Tip.Umbrella -> R.string.tip_umbrella
    Tip.TakeCareOnRoads -> R.string.tip_take_care_on_roads
    Tip.WarmCoat -> R.string.tip_warm_coat
    Tip.Jacket -> R.string.tip_jacket
    Tip.LightLayer -> R.string.tip_light_layer
    Tip.ShortSleeves -> R.string.tip_short_sleeves
    Tip.KeepCool -> R.string.tip_keep_cool
}

@StringRes
fun WindLevel.label(): Int = when (this) {
    WindLevel.Calm -> R.string.wind_calm
    WindLevel.Breezy -> R.string.wind_breezy
    WindLevel.Windy -> R.string.wind_windy
    WindLevel.Strong -> R.string.wind_strong
}

@StringRes
fun HumidityLevel.label(): Int = when (this) {
    HumidityLevel.Dry -> R.string.humidity_dry
    HumidityLevel.Comfortable -> R.string.humidity_comfortable
    HumidityLevel.Humid -> R.string.humidity_humid
}

@StringRes
fun VisibilityLevel.label(): Int = when (this) {
    VisibilityLevel.Poor -> R.string.visibility_poor
    VisibilityLevel.Hazy -> R.string.visibility_hazy
    VisibilityLevel.Clear -> R.string.visibility_clear
}

@StringRes
fun PressureLevel.label(): Int = when (this) {
    PressureLevel.Low -> R.string.pressure_low
    PressureLevel.Normal -> R.string.pressure_normal
    PressureLevel.High -> R.string.pressure_high
}
