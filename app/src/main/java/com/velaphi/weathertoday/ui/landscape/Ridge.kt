package com.velaphi.weathertoday.ui.landscape

import com.velaphi.weathertoday.domain.model.Condition
import com.velaphi.weathertoday.domain.model.WeatherReport
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sign

private const val DAY = 86_400L
private const val GOLDEN_SECONDS = 45 * 60L

/** Smaller changes than this many degrees make a low hill rather than a tall one. */
private const val MIN_SPAN = 6.0

data class RidgePoint(
    val time: Long,
    val temperature: Double,
    val rainChance: Int,
    val condition: Condition,
    val isNight: Boolean
)

/** The weather at one place on the ridge. */
data class Moment(
    val time: Long,
    val temperature: Double,
    val rainChance: Int,
    val condition: Condition,
    val isNight: Boolean,
    /** How far the sun, or at night the moon, has crossed the sky: 0 to 1. */
    val skyProgress: Float,
    /** Close to sunrise or sunset. */
    val isGolden: Boolean
)

/** The temperature from now until the last hourly forecast, as a smooth line from 0 to 1. */
class Ridge(private val report: WeatherReport) {

    val points: List<RidgePoint> = buildList {
        val ahead = report.hourly.filter { it.time > report.fetchedAt }.sortedBy { it.time }
            .distinctBy { it.time }
        val current = report.current
        add(
            RidgePoint(
                report.fetchedAt, current.temperature, ahead.firstOrNull()?.rainChance ?: 0,
                current.condition, current.isNight
            )
        )
        ahead.mapTo(this) {
            RidgePoint(it.time, it.temperature, it.rainChance, it.condition, it.isNight)
        }
    }

    val canLookAhead get() = points.size > 1

    private val start = points.first().time
    private val length = (points.last().time - start).coerceAtLeast(1)
    private val slopes = slopes()
    private val low = points.minOf { it.temperature }
    private val high = points.maxOf { it.temperature }

    fun fractionOf(point: RidgePoint): Float = (point.time - start).toFloat() / length

    /**
     * The points worth a label: now, the warmest and the coldest first, then others as far as
     * they fit with at least [minGap] of the ridge between them.
     */
    fun landmarks(minGap: Float): List<RidgePoint> {
        val byImportance = listOf(
            points.first(), points.maxBy { it.temperature }, points.minBy { it.temperature }, points.last()
        ) + points
        val chosen = mutableListOf<RidgePoint>()
        byImportance.forEach { point ->
            // The small margin allows for rounding.
            if (chosen.none { abs(fractionOf(it) - fractionOf(point)) < minGap - 0.001f }) chosen += point
        }
        return chosen.sortedBy { it.time }
    }

    /** 0 at the coldest and 1 at the warmest, but nearer the middle on a steady day. */
    fun heightAt(fraction: Float): Float {
        val middle = (low + high) / 2
        val span = (high - low).coerceAtLeast(MIN_SPAN)
        return (0.5 + (temperatureAt(timeAt(fraction)) - middle) / span).toFloat().coerceIn(0f, 1f)
    }

    fun momentAt(fraction: Float): Moment {
        val time = timeAt(fraction)
        val nearest = points.minBy { abs(it.time - time) }
        val before = points.last { it.time <= time }
        val after = points.firstOrNull { it.time > time } ?: before
        val between = if (after === before) 0.0
        else (time - before.time).toDouble() / (after.time - before.time)
        val sky = skyAt(time, nearest.isNight)
        return Moment(
            time = time,
            temperature = temperatureAt(time),
            rainChance = (before.rainChance + between * (after.rainChance - before.rainChance)).toInt(),
            condition = nearest.condition,
            isNight = sky.isNight,
            skyProgress = sky.progress,
            isGolden = sky.isGolden
        )
    }

    private fun timeAt(fraction: Float) =
        if (canLookAhead) start + (length * fraction.coerceIn(0f, 1f).toDouble()).toLong() else start

    private class Sky(val isNight: Boolean, val progress: Float, val isGolden: Boolean)

    private fun skyAt(time: Long, fallbackIsNight: Boolean): Sky {
        val sunrise = report.current.sunrise
        val daylight = report.current.sunset - sunrise
        // Polar day and night have no sunrise or sunset.
        if (sunrise <= 0 || daylight !in 1 until DAY) return Sky(fallbackIsNight, 0.5f, false)
        val sinceSunrise = (time - sunrise).mod(DAY)
        val isNight = sinceSunrise >= daylight
        val progress = if (isNight) (sinceSunrise - daylight).toFloat() / (DAY - daylight)
        else sinceSunrise.toFloat() / daylight
        val toSunrise = min(sinceSunrise, DAY - sinceSunrise)
        val toSunset = abs(sinceSunrise - daylight)
        return Sky(isNight, progress, min(toSunrise, toSunset) <= GOLDEN_SECONDS)
    }

    /**
     * A monotone cubic (Fritsch-Carlson): smooth, but never warmer or colder than the forecasts
     * on either side.
     */
    private fun temperatureAt(time: Long): Double {
        val i = points.indexOfLast { it.time <= time }.coerceAtLeast(0)
        if (i >= points.lastIndex) return points.last().temperature
        val (a, b) = points[i] to points[i + 1]
        val width = (b.time - a.time).toDouble()
        val t = (time - a.time) / width
        val t2 = t * t
        val t3 = t2 * t
        return (2 * t3 - 3 * t2 + 1) * a.temperature + (t3 - 2 * t2 + t) * width * slopes[i] +
            (3 * t2 - 2 * t3) * b.temperature + (t3 - t2) * width * slopes[i + 1]
    }

    private fun slopes(): List<Double> {
        val steps = points.zipWithNext { a, b ->
            (b.temperature - a.temperature) / (b.time - a.time)
        }
        return points.indices.map { i ->
            val left = steps.getOrNull(i - 1)
            val right = steps.getOrNull(i)
            when {
                left == null || right == null -> 0.0
                left.sign != right.sign || left == 0.0 -> 0.0
                else -> left.sign * min((abs(left) + abs(right)) / 2, 3 * min(abs(left), abs(right)))
            }
        }
    }
}
