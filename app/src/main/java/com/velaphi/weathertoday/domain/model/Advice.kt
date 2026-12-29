package com.velaphi.weathertoday.domain.model

/** The weather in plain words: "[feel] and [note]", then what to do about it. */
data class Advice(
    val feel: Feel,
    val note: Note,
    val tip: Tip,
    /** When it is dry now but rain is likely later, the time of that rain. */
    val rainAt: Long? = null
)

enum class Feel { Freezing, Cold, Cool, Mild, Warm, Hot }

enum class Note { Sunny, Clear, Cloudy, Windy, Wet, Stormy, Snowy, Misty }

enum class Tip {
    StayInside, WrapUp, WarmRaincoat, Raincoat, Umbrella, TakeCareOnRoads,
    WarmCoat, Jacket, LightLayer, ShortSleeves, KeepCool
}

enum class WindLevel { Calm, Breezy, Windy, Strong }
enum class HumidityLevel { Dry, Comfortable, Humid }
enum class VisibilityLevel { Poor, Hazy, Clear }
enum class PressureLevel { Low, Normal, High }

private const val WINDY = 8.0 // metres per second, about 29 km/h
private const val LIKELY = 50 // percent
private const val RAIN_WARNING_SECONDS = 12 * 3600L

private val Condition.isWet get() = this == Condition.Rain || this == Condition.Thunderstorm

fun feel(celsius: Double): Feel = when {
    celsius < 0 -> Feel.Freezing
    celsius < 10 -> Feel.Cold
    celsius < 17 -> Feel.Cool
    celsius < 22 -> Feel.Mild
    celsius < 29 -> Feel.Warm
    else -> Feel.Hot
}

fun WeatherReport.advice(): Advice {
    val feel = feel(current.feelsLike)
    val isWindy = current.windSpeed >= WINDY
    val rainAt = if (current.condition.isWet) null else hourly.firstOrNull {
        it.condition.isWet && it.rainChance >= LIKELY &&
            it.time > fetchedAt && it.time <= fetchedAt + RAIN_WARNING_SECONDS
    }?.time
    return Advice(
        feel = feel,
        note = note(current.condition, current.isNight, isWindy),
        tip = tip(feel, current.condition, isWindy, expectsRain = rainAt != null),
        rainAt = rainAt
    )
}

fun DailyForecast.advice(): Advice = forecastAdvice(high, condition, rainChance, isNight = false)

/** Advice for a time to come, for which only this much is known. */
fun forecastAdvice(temperature: Double, condition: Condition, rainChance: Int, isNight: Boolean): Advice {
    val feel = feel(temperature)
    val expectsRain = rainChance >= LIKELY && condition != Condition.Snow
    return Advice(
        feel = feel,
        note = note(condition, isNight, isWindy = false),
        tip = tip(feel, condition, isWindy = false, expectsRain = expectsRain)
    )
}

private fun note(condition: Condition, isNight: Boolean, isWindy: Boolean) = when (condition) {
    Condition.Thunderstorm -> Note.Stormy
    Condition.Snow -> Note.Snowy
    Condition.Rain -> Note.Wet
    else -> when {
        isWindy -> Note.Windy
        condition == Condition.Mist -> Note.Misty
        condition == Condition.Clouds -> Note.Cloudy
        isNight -> Note.Clear
        else -> Note.Sunny
    }
}

private fun tip(feel: Feel, condition: Condition, isWindy: Boolean, expectsRain: Boolean) = when {
    condition == Condition.Thunderstorm -> Tip.StayInside
    condition == Condition.Snow -> Tip.WrapUp
    condition == Condition.Rain || expectsRain -> when {
        feel <= Feel.Cold -> Tip.WarmRaincoat
        isWindy -> Tip.Raincoat
        else -> Tip.Umbrella
    }
    feel == Feel.Freezing -> Tip.WrapUp
    condition == Condition.Mist -> Tip.TakeCareOnRoads
    feel == Feel.Cold -> Tip.WarmCoat
    feel == Feel.Cool -> Tip.Jacket
    feel == Feel.Hot -> Tip.KeepCool
    feel == Feel.Mild || isWindy -> Tip.LightLayer
    else -> Tip.ShortSleeves
}

val CurrentWeather.windLevel
    get() = when {
        windSpeed < 2 -> WindLevel.Calm
        windSpeed < WINDY -> WindLevel.Breezy
        windSpeed < 14 -> WindLevel.Windy
        else -> WindLevel.Strong
    }

val CurrentWeather.humidityLevel
    get() = when {
        humidity < 30 -> HumidityLevel.Dry
        humidity <= 65 -> HumidityLevel.Comfortable
        else -> HumidityLevel.Humid
    }

val CurrentWeather.visibilityLevel
    get() = visibilityMeters?.let {
        when {
            it < 2_000 -> VisibilityLevel.Poor
            it < 8_000 -> VisibilityLevel.Hazy
            else -> VisibilityLevel.Clear
        }
    }

val CurrentWeather.pressureLevel
    get() = when {
        pressure < 1005 -> PressureLevel.Low
        pressure <= 1020 -> PressureLevel.Normal
        else -> PressureLevel.High
    }
