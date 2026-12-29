package com.velaphi.weathertoday.ui

import com.velaphi.weathertoday.domain.model.City
import com.velaphi.weathertoday.domain.model.TemperatureUnit
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.SimpleTimeZone
import kotlin.math.roundToInt

fun formatTemperature(celsius: Double, unit: TemperatureUnit): String {
    val value = if (unit == TemperatureUnit.Fahrenheit) celsius * 9 / 5 + 32 else celsius
    return "${value.roundToInt()}°"
}

/** Speed in the unit that goes with [unit]: miles or kilometres per hour. */
fun windSpeed(metersPerSecond: Double, unit: TemperatureUnit): Int =
    (metersPerSecond * if (unit == TemperatureUnit.Fahrenheit) 2.23694 else 3.6).roundToInt()

/** Formats a time as it reads on a clock at the place itself, not on the phone. */
fun formatTime(epochSeconds: Long, utcOffsetSeconds: Int, pattern: String): String =
    SimpleDateFormat(pattern, Locale.getDefault())
        .apply { timeZone = SimpleTimeZone(utcOffsetSeconds * 1000, "local") }
        .format(Date(epochSeconds * 1000))

fun isSameDay(a: Long, b: Long, utcOffsetSeconds: Int): Boolean =
    (a + utcOffsetSeconds).floorDiv(86_400L) == (b + utcOffsetSeconds).floorDiv(86_400L)

fun City.regionLabel(): String = listOfNotNull(region, country).joinToString(", ")
