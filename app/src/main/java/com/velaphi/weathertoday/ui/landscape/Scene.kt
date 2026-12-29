package com.velaphi.weathertoday.ui.landscape

import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.velaphi.weathertoday.domain.model.Condition
import com.velaphi.weathertoday.ui.theme.Marigold
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/** Keeps the handle clear of the edge, where a swipe means "back". */
private val EdgeSpace = 36.dp
private const val LOOP_MILLIS = 60_000

/** The size of the glow around the sun, compared with the sun. */
private const val HALO = 1.45f

/** Text under one place on the ridge. */
data class RidgeLabel(val fraction: Float, val temperature: String, val time: String)

/** Lets every colour of [target] fade to its new value. */
@Composable
fun animatedPalette(target: PaperPalette): PaperPalette {
    @Composable
    fun fade(color: Color) = animateColorAsState(color, tween(500), label = "paper").value
    return PaperPalette(
        sky = fade(target.sky),
        orb = fade(target.orb),
        farHills = fade(target.farHills),
        ridge = fade(target.ridge),
        ground = fade(target.ground),
        ink = fade(target.ink),
        paper = fade(target.paper)
    )
}

/** Sky, hills and weather at [moment]. The front hill is the temperature, with a handle on it. */
@Composable
fun LandscapeScene(
    ridge: Ridge,
    moment: Moment,
    fraction: Float,
    labels: List<RidgeLabel>,
    palette: PaperPalette,
    onLookAhead: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val measurer = rememberTextMeasurer()
    val texts = remember(labels, measurer) {
        labels.map {
            Triple(
                it.fraction,
                measurer.measure(it.temperature, TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold)),
                measurer.measure(it.time, TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium))
            )
        }
    }
    val heights = remember(ridge) { FloatArray(CURVE_STEPS + 1) { ridge.heightAt(it / CURVE_STEPS.toFloat()) } }
    val skyProgress by animateFloatAsState(moment.skyProgress, label = "sun")
    val phase = weatherPhase(moves = moment.condition != Condition.Clear)
    val lookAhead by rememberUpdatedState(onLookAhead)

    val input = if (!ridge.canLookAhead) Modifier else Modifier
        .pointerInput(ridge) {
            detectTapGestures { lookAhead(fractionAt(it.x, size.width, EdgeSpace.toPx())) }
        }
        .pointerInput(ridge) {
            detectHorizontalDragGestures { change, _ ->
                change.consume()
                lookAhead(fractionAt(change.position.x, size.width, EdgeSpace.toPx()))
            }
        }

    Canvas(modifier.then(input)) {
        val labelHeight = texts.maxOfOrNull { it.second.size.height + it.third.size.height } ?: 0
        val curve = Curve(
            heights, size.width, EdgeSpace.toPx(),
            top = size.height * 0.42f,
            bottom = (size.height - labelHeight - 20.dp.toPx())
        )
        clipRect {
            if (moment.isNight && moment.condition == Condition.Clear) stars(palette)
            if (moment.condition != Condition.Thunderstorm) {
                sunOrMoon(palette, skyProgress, moment.isNight, moment.condition)
            }
            if (moment.condition != Condition.Clear) clouds(palette, moment, phase.value)
            hills(palette.farHills, baseline = 0.5f, swing = 0.07f, shift = 0.4f)
            if (moment.condition == Condition.Mist) mistBands(palette, phase.value)
            if (moment.condition == Condition.Thunderstorm) lightningBolt()
            ridge(curve, palette, isSnowy = moment.condition == Condition.Snow)
            when (moment.condition) {
                Condition.Rain, Condition.Thunderstorm -> rain(curve, palette, phase.value)
                Condition.Snow -> snow(curve, phase.value)
                else -> Unit
            }
        }
        texts.forEach { (at, temperature, time) -> ridgeLabel(curve, at, temperature, time, palette) }
        if (ridge.canLookAhead) handle(curve, fraction, palette)
    }
}

private fun fractionAt(x: Float, width: Int, edge: Float) =
    ((x - edge) / (width - 2 * edge)).coerceIn(0f, 1f)

/** Runs from 0 to 1 and starts again, or stays at 0 when the phone's animations are off. */
@Composable
private fun weatherPhase(moves: Boolean): State<Float> {
    val resolver = LocalContext.current.contentResolver
    val animationsOff = remember {
        Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    if (!moves || animationsOff) return remember { mutableFloatStateOf(0f) }
    return rememberInfiniteTransition(label = "weather").animateFloat(
        0f, 1f, infiniteRepeatable(tween(LOOP_MILLIS, easing = LinearEasing)), label = "phase"
    )
}

private const val CURVE_STEPS = 96

/** The ridge in pixels. */
private class Curve(
    private val heights: FloatArray,
    val width: Float,
    private val edge: Float,
    private val top: Float,
    private val bottom: Float
) {
    fun x(fraction: Float) = edge + (width - 2 * edge) * fraction

    fun y(x: Float): Float {
        val at = ((x - edge) / (width - 2 * edge)).coerceIn(0f, 1f) * CURVE_STEPS
        val i = at.toInt().coerceAtMost(CURVE_STEPS - 1)
        val height = heights[i] + (heights[i + 1] - heights[i]) * (at - i)
        return bottom + (top - bottom) * height
    }

    fun line(offset: Float = 0f) = Path().apply {
        moveTo(0f, y(0f) + offset)
        for (step in 0..CURVE_STEPS) x(step / CURVE_STEPS.toFloat()).let { lineTo(it, y(it) + offset) }
        lineTo(width, y(width) + offset)
    }
}

private fun DrawScope.stars(palette: PaperPalette) {
    val random = Random(7)
    repeat(26) {
        drawCircle(
            palette.orb.copy(alpha = 0.35f + 0.5f * random.nextFloat()),
            radius = (0.8f + 1.2f * random.nextFloat()).dp.toPx(),
            center = Offset(random.nextFloat() * size.width, size.height * (0.12f + 0.3f * random.nextFloat()))
        )
    }
}

private fun DrawScope.sunOrMoon(palette: PaperPalette, progress: Float, isNight: Boolean, condition: Condition) {
    val radius = 32.dp.toPx()
    val horizon = size.height * 0.46f
    val center = Offset(
        size.width * (0.15f + 0.7f * progress),
        horizon + (radius * HALO + 2.dp.toPx() - horizon) * sin(PI * progress).toFloat()
    )
    val color = if (condition == Condition.Mist) lerp(palette.orb, palette.sky, 0.3f) else palette.orb
    if (isNight) {
        val full = Path().apply { addOval(circle(center, radius)) }
        val shadow = Path().apply {
            addOval(circle(center + Offset(radius * 0.5f, -radius * 0.25f), radius * 0.85f))
        }
        drawPath(Path.combine(PathOperation.Difference, full, shadow), color)
    } else {
        drawCircle(color.copy(alpha = 0.25f), radius * HALO, center)
        drawCircle(color, radius, center)
    }
    // Most of it is behind a cloud in dull weather.
    if (condition == Condition.Clouds || condition == Condition.Rain || condition == Condition.Snow) {
        val width = radius * 3f
        paperCloud(cloudColor(palette, isNight), center.x - width * 0.35f, center.y + radius * 0.1f, width)
    }
}

private fun cloudColor(palette: PaperPalette, isNight: Boolean) =
    lerp(palette.sky, Color.White, if (isNight) 0.22f else 0.6f)

private fun circle(center: Offset, radius: Float) =
    Rect(center - Offset(radius, radius), Size(radius * 2, radius * 2))

private fun DrawScope.clouds(palette: PaperPalette, moment: Moment, phase: Float) {
    val color = cloudColor(palette, moment.isNight)
    cloud(color, start = 0.12f + phase, y = 0.13f, width = 120.dp.toPx())
    cloud(lerp(color, palette.farHills, 0.35f), start = 0.55f + 2 * phase, y = 0.27f, width = 92.dp.toPx())
    if (moment.condition != Condition.Mist) {
        cloud(lerp(color, palette.sky, 0.3f), start = 0.8f + phase, y = 0.06f, width = 76.dp.toPx())
    }
}

/** One paper cloud. [start] may run past 1: it then comes back in from the left. */
private fun DrawScope.cloud(color: Color, start: Float, y: Float, width: Float) {
    val left = (start % 1f) * (size.width + width) - width
    paperCloud(color, left, size.height * y + width * 0.18f, width)
}

private fun DrawScope.paperCloud(color: Color, left: Float, top: Float, width: Float) {
    val height = width * 0.3f
    drawRoundRect(color, Offset(left, top), Size(width, height), CornerRadius(height / 2))
    drawCircle(color, height * 0.75f, Offset(left + width * 0.36f, top + height * 0.2f))
    drawCircle(color, height * 0.55f, Offset(left + width * 0.65f, top + height * 0.25f))
}

private fun DrawScope.hills(color: Color, baseline: Float, swing: Float, shift: Float) {
    val path = Path().apply {
        moveTo(0f, size.height)
        for (step in 0..48) {
            val x = step / 48f
            val wave = sin(2 * PI * (x * 1.3 + shift)) + 0.5 * sin(2 * PI * (x * 2.9 + shift))
            lineTo(x * size.width, size.height * (baseline + swing * wave.toFloat()))
        }
        lineTo(size.width, size.height)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.mistBands(palette: PaperPalette, phase: Float) {
    val color = lerp(palette.farHills, palette.sky, 0.65f)
    listOf(0.36f to 0.1f, 0.47f to 0.45f, 0.58f to 0.2f).forEach { (y, left) ->
        val sway = 24.dp.toPx() * sin(2 * PI * (phase * 3 + left)).toFloat()
        drawRoundRect(
            color,
            Offset(size.width * left + sway, size.height * y),
            Size(size.width * 0.5f, 14.dp.toPx()),
            CornerRadius(7.dp.toPx())
        )
    }
}

/** Still on purpose: flashes can trigger seizures. */
private fun DrawScope.lightningBolt() {
    val unit = 10.dp.toPx()
    val at = Offset(size.width * 0.66f, size.height * 0.2f)
    val points = listOf(1.2f to 0f, -1f to 4f, 0.4f to 4f, -0.6f to 8f, 2.4f to 3f, 0.9f to 3f, 2.4f to 0f)
    drawPath(
        Path().apply {
            points.forEachIndexed { i, (x, y) ->
                if (i == 0) moveTo(at.x + x * unit, at.y + y * unit) else lineTo(at.x + x * unit, at.y + y * unit)
            }
            close()
        },
        Marigold
    )
}

private fun DrawScope.ridge(curve: Curve, palette: PaperPalette, isSnowy: Boolean) {
    val hill = curve.line().apply {
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(hill, palette.ridge)
    if (isSnowy) {
        val width = 10.dp.toPx()
        drawPath(curve.line(-width / 3), Color.White, style = Stroke(width, cap = StrokeCap.Round))
    }
}

private fun DrawScope.rain(curve: Curve, palette: PaperPalette, phase: Float) {
    val random = Random(3)
    val length = 14.dp.toPx()
    val color = lerp(palette.sky, Color.White, 0.55f)
    repeat(46) {
        val x = random.nextFloat() * size.width
        val y = (random.nextFloat() + phase * 50) % 1f * curve.y(x)
        drawLine(
            color, Offset(x, y - length), Offset(x - length * 0.25f, y),
            strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.snow(curve: Curve, phase: Float) {
    val random = Random(5)
    repeat(44) {
        val sway = 10.dp.toPx() * sin(2 * PI * (phase * 10 + random.nextFloat())).toFloat()
        val x = random.nextFloat() * size.width
        val y = (random.nextFloat() + phase * 8) % 1f * curve.y(x)
        drawCircle(Color.White, (1.5f + 2 * random.nextFloat()).dp.toPx(), Offset(x + sway, y))
    }
}

private fun DrawScope.ridgeLabel(
    curve: Curve,
    fraction: Float,
    temperature: TextLayoutResult,
    time: TextLayoutResult,
    palette: PaperPalette
) {
    val x = curve.x(fraction)
    val half = maxOf(temperature.size.width, time.size.width) / 2f
    // Below the lowest part of the slope above it, so that it never sticks out.
    val top = listOf(x - half, x, x + half).maxOf(curve::y) + 14.dp.toPx()
    drawText(temperature, palette.paper, Offset(x - temperature.size.width / 2f, top))
    drawText(time, palette.paper, Offset(x - time.size.width / 2f, top + temperature.size.height))
}

private fun DrawScope.handle(curve: Curve, fraction: Float, palette: PaperPalette) {
    val center = Offset(curve.x(fraction), curve.y(curve.x(fraction)))
    drawCircle(palette.ridge, 14.dp.toPx(), center)
    drawCircle(palette.paper, 11.dp.toPx(), center)
    drawCircle(Marigold, 6.dp.toPx(), center)
}

/** Where the ground meets the ridge, with a house whose windows light up at night. */
@Composable
fun GroundEdge(palette: PaperPalette, isNight: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        drawRect(palette.ridge)
        hills(palette.ground, baseline = 0.72f, swing = 0.09f, shift = 0.1f)
        tree(palette.ground, x = 0.60f, height = 40.dp.toPx())
        tree(palette.ground, x = 0.65f, height = 30.dp.toPx())
        house(palette, isNight, x = 0.76f)
        tree(palette.ground, x = 0.92f, height = 34.dp.toPx())
    }
}

private fun DrawScope.tree(color: Color, x: Float, height: Float) {
    val base = size.height * 0.86f
    val center = size.width * x
    drawPath(
        Path().apply {
            moveTo(center, base - height)
            lineTo(center + height * 0.3f, base)
            lineTo(center - height * 0.3f, base)
            close()
        },
        color
    )
}

private fun DrawScope.house(palette: PaperPalette, isNight: Boolean, x: Float) {
    val width = 38.dp.toPx()
    val wall = 24.dp.toPx()
    val left = size.width * x
    val top = size.height * 0.86f - wall
    drawRect(palette.ground, Offset(left, top), Size(width, wall + 4.dp.toPx()))
    drawPath(
        Path().apply {
            moveTo(left - 5.dp.toPx(), top)
            lineTo(left + width / 2, top - 16.dp.toPx())
            lineTo(left + width + 5.dp.toPx(), top)
            close()
        },
        palette.ground
    )
    val pane = 7.dp.toPx()
    val window = if (isNight) Marigold else lerp(palette.ground, palette.ridge, 0.7f)
    listOf(0.2f, 0.6f).forEach {
        drawRect(window, Offset(left + width * it, top + 6.dp.toPx()), Size(pane, pane))
    }
}

/** Plain hills along the bottom, for screens that have no weather to show. */
fun Modifier.paperHills(palette: PaperPalette, hasStars: Boolean = true) = drawBehind {
    drawRect(palette.sky)
    if (hasStars) stars(palette)
    hills(palette.farHills, baseline = 0.80f, swing = 0.03f, shift = 0.4f)
    hills(palette.ridge, baseline = 0.87f, swing = 0.025f, shift = 0.9f)
    hills(palette.ground, baseline = 0.94f, swing = 0.02f, shift = 0.1f)
}
