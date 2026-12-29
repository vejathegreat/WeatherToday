package com.velaphi.weathertoday.ui.landscape

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.velaphi.weathertoday.domain.model.Condition
import com.velaphi.weathertoday.ui.theme.Paper

/** The colours of the paper layers, from back to front. */
data class PaperPalette(
    val sky: Color,
    /** The sun or the moon. */
    val orb: Color,
    val farHills: Color,
    val ridge: Color,
    val ground: Color,
    /** Text on the sky. */
    val ink: Color,
    /** Text on the ridge and the ground. */
    val paper: Color = Paper
)

private val ClearDay = PaperPalette(
    Color(0xFFFBE0A6), Color(0xFFE4572E), Color(0xFFF2A65A), Color(0xFF1F6B5E), Color(0xFF0E3B36), Color(0xFF3A1D0A)
)
private val ClearNight = PaperPalette(
    Color(0xFF1A1A44), Color(0xFFFAEEDA), Color(0xFF2E2B6B), Color(0xFF4B3F99), Color(0xFF110E2C), Paper
)
private val Golden = PaperPalette(
    Color(0xFFF5C4B3), Color(0xFFD85A30), Color(0xFFED93B1), Color(0xFF72243E), Color(0xFF26215C), Color(0xFF4A1B0C)
)
private val Clouds = PaperPalette(
    Color(0xFFDCD6E8), Color(0xFFF2B872), Color(0xFFB3A8CC), Color(0xFF5B4B7D), Color(0xFF2B2342), Color(0xFF2B2342)
)
private val Rain = PaperPalette(
    Color(0xFFA9CCD0), Color(0xFFF0D9A8), Color(0xFF6FA3AB), Color(0xFF1F5A68), Color(0xFF0E2F3A), Color(0xFF0C2A33)
)
private val Storm = PaperPalette(
    Color(0xFF3A2B57), Color(0xFFF6C445), Color(0xFF5A3F7D), Color(0xFF7A2F5C), Color(0xFF1E1433), Paper
)
private val Snow = PaperPalette(
    Color(0xFFD5E6F2), Color(0xFFFFC978), Color(0xFFA9C8DF), Color(0xFF3B6A94), Color(0xFF16324F), Color(0xFF16324F)
)
private val Mist = PaperPalette(
    Color(0xFFE3DDD0), Color(0xFFF7F0DC), Color(0xFFC4BBAA), Color(0xFF645F52), Color(0xFF35322B), Color(0xFF35322B)
)

fun paperPalette(condition: Condition, isNight: Boolean, isGolden: Boolean): PaperPalette {
    if (condition == Condition.Clear) {
        return if (isGolden) Golden else if (isNight) ClearNight else ClearDay
    }
    val day = when (condition) {
        Condition.Clouds -> Clouds
        Condition.Rain -> Rain
        Condition.Thunderstorm -> Storm
        Condition.Snow -> Snow
        else -> Mist
    }
    if (!isNight) return day
    return PaperPalette(
        sky = lerp(day.sky, ClearNight.sky, 0.85f),
        orb = ClearNight.orb,
        farHills = lerp(day.farHills, ClearNight.farHills, 0.75f),
        ridge = lerp(day.ridge, ClearNight.ridge, 0.3f),
        ground = lerp(day.ground, ClearNight.ground, 0.6f),
        ink = Paper
    )
}
