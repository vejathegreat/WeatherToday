package com.velaphi.weathertoday.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.velaphi.weathertoday.R
import com.velaphi.weathertoday.domain.model.Advice
import com.velaphi.weathertoday.domain.model.CurrentWeather
import com.velaphi.weathertoday.domain.model.DailyForecast
import com.velaphi.weathertoday.domain.model.TemperatureUnit
import com.velaphi.weathertoday.domain.model.WeatherError
import com.velaphi.weathertoday.domain.model.WeatherReport
import com.velaphi.weathertoday.domain.model.advice
import com.velaphi.weathertoday.domain.model.forecastAdvice
import com.velaphi.weathertoday.domain.model.humidityLevel
import com.velaphi.weathertoday.domain.model.pressureLevel
import com.velaphi.weathertoday.domain.model.visibilityLevel
import com.velaphi.weathertoday.domain.model.windLevel
import com.velaphi.weathertoday.ui.landscape.GroundEdge
import com.velaphi.weathertoday.ui.landscape.LandscapeScene
import com.velaphi.weathertoday.ui.landscape.Moment
import com.velaphi.weathertoday.ui.landscape.PaperPalette
import com.velaphi.weathertoday.ui.landscape.Ridge
import com.velaphi.weathertoday.ui.landscape.RidgeLabel
import com.velaphi.weathertoday.ui.theme.Marigold
import kotlin.math.min
import kotlin.math.roundToInt

private const val LARGE_TEXT = 1.3f
private val MaxTextWidth = 640.dp
private val SidePadding = 24.dp

/**
 * @param lookAhead the chosen place on the ridge from 0 to 1, or null for now
 * @param moment the weather at that place, which the scene shows
 */
@Composable
fun WeatherContent(
    report: WeatherReport,
    ridge: Ridge,
    lookAhead: Float?,
    moment: Moment,
    palette: PaperPalette,
    unit: TemperatureUnit,
    error: WeatherError?,
    onLookAhead: (Float?) -> Unit,
    onErrorAction: () -> Unit,
    bottomPadding: Dp
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .background(palette.ground)
        ) {
            Layer(palette.sky, palette.ink) {
                if (error != null) StaleBanner(report, error, palette, onErrorAction)
                if (lookAhead == null) Now(report, unit) else Later(report, moment, unit)
            }
            Scene(report, ridge, lookAhead, moment, palette, unit, onLookAhead)
            if (ridge.canLookAhead) {
                Layer(palette.ridge, palette.paper) {
                    Readout(report, moment.takeIf { lookAhead != null }) { onLookAhead(null) }
                }
            }
            GroundEdge(palette, moment.isNight, Modifier.fillMaxWidth().height(72.dp))
            Layer(palette.ground, palette.paper) {
                if (report.daily.isNotEmpty()) Days(report, unit, palette)
                Readings(report, unit)
                Spacer(Modifier.height(bottomPadding + 24.dp))
            }
        }
    }
}

/** A full-width sheet of paper whose text stays at a readable width. */
@Composable
private fun Layer(
    color: Color,
    contentColor: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(Modifier.fillMaxWidth().background(color), Alignment.TopCenter) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Column(
                Modifier.widthIn(max = MaxTextWidth).fillMaxWidth().padding(horizontal = SidePadding),
                content = content
            )
        }
    }
}

@Composable
private fun StaleBanner(
    report: WeatherReport,
    error: WeatherError,
    palette: PaperPalette,
    onAction: () -> Unit
) {
    val time = formatTime(report.fetchedAt, report.utcOffsetSeconds, "EEE HH:mm")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.ground)
            .clickable(role = Role.Button, onClick = onAction)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(error.title()), color = palette.paper, style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(R.string.showing_weather_from, time),
                color = palette.paper,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = stringResource(
                if (error == WeatherError.PermissionRequired) R.string.allow_location
                else R.string.try_again
            ),
            style = MaterialTheme.typography.titleMedium,
            color = Marigold
        )
    }
}

@Composable
private fun Now(report: WeatherReport, unit: TemperatureUnit) {
    val current = report.current
    val advice = report.advice()
    val rain = advice.rainAt?.let {
        stringResource(R.string.rain_likely, formatTime(it, report.utcOffsetSeconds, "HH:mm")) + " "
    }
    Summary(
        temperature = formatTemperature(current.temperature, unit),
        first = current.description.ifEmpty { stringResource(current.condition.label()) },
        second = stringResource(R.string.feels_like, formatTemperature(current.feelsLike, unit)),
        advice = advice,
        tip = rain.orEmpty() + stringResource(advice.tip.label())
    )
}

/** The same as [Now], for the time chosen on the ridge. */
@Composable
private fun Later(report: WeatherReport, moment: Moment, unit: TemperatureUnit) {
    val advice = with(moment) { forecastAdvice(temperature, condition, rainChance, isNight) }
    Summary(
        temperature = formatTemperature(moment.temperature, unit),
        first = moment.dayAndTime(report),
        second = stringResource(moment.condition.label()),
        advice = advice,
        tip = stringResource(advice.tip.label())
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Summary(temperature: String, first: String, second: String, advice: Advice, tip: String) {
    // Already huge, so it grows only a little with the phone's text size.
    val density = LocalDensity.current
    val numberSize = with(density) { (88 * min(fontScale, LARGE_TEXT)).dp.toSp() }
    Text(
        text = temperature,
        fontSize = numberSize,
        lineHeight = numberSize * 1.05f,
        letterSpacing = (-0.02).em,
        fontWeight = FontWeight.Bold
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(first, style = MaterialTheme.typography.titleMedium)
        Text(second, style = MaterialTheme.typography.titleMedium)
    }
    Spacer(Modifier.height(16.dp))
    Text(
        text = advice.headline(),
        style = MaterialTheme.typography.headlineMedium,
        modifier = Modifier.semantics { heading() }
    )
    // Always two lines, so that the hills stay put while a finger slides along them.
    Text(tip, style = MaterialTheme.typography.titleLarge, minLines = 2)
}

@Composable
private fun Advice.headline() =
    stringResource(R.string.feel_and_note, stringResource(feel.label()), stringResource(note.label()))

@Composable
private fun Scene(
    report: WeatherReport,
    ridge: Ridge,
    lookAhead: Float?,
    moment: Moment,
    palette: PaperPalette,
    unit: TemperatureUnit,
    onLookAhead: (Float?) -> Unit
) {
    val now = stringResource(R.string.now)
    val fontScale = LocalDensity.current.fontScale
    val labels = remember(ridge, unit, now, fontScale) {
        ridge.landmarks(minGap = if (fontScale > LARGE_TEXT) 0.35f else 0.18f).map { point ->
            RidgeLabel(
                fraction = ridge.fractionOf(point),
                temperature = formatTemperature(point.temperature, unit),
                time = if (point === ridge.points.first()) now else formatTime(point.time, report.utcOffsetSeconds, "HH:mm")
            )
        }
    }
    val name = stringResource(R.string.next_24_hours)
    val spoken = if (lookAhead == null) now else moment.describe(report, unit)
    val slider = if (!ridge.canLookAhead) Modifier else Modifier.semantics {
        contentDescription = name
        stateDescription = spoken
        progressBarRangeInfo = ProgressBarRangeInfo(lookAhead ?: 0f, 0f..1f, ridge.points.size - 2)
        setProgress { onLookAhead(it.coerceIn(0f, 1f)); true }
    }
    LandscapeScene(
        ridge = ridge,
        moment = moment,
        fraction = lookAhead ?: 0f,
        labels = labels,
        palette = palette,
        onLookAhead = onLookAhead,
        modifier = Modifier
            .fillMaxWidth()
            .height(280.dp + 32.dp * (fontScale - 1).coerceAtLeast(0f))
            .background(palette.sky)
            .then(slider)
    )
}

@Composable
private fun Moment.dayAndTime(report: WeatherReport): String {
    val isToday = isSameDay(time, report.fetchedAt, report.utcOffsetSeconds)
    return stringResource(if (isToday) R.string.today else R.string.tomorrow) + " " +
        formatTime(time, report.utcOffsetSeconds, "HH:mm")
}

/** For example "Tomorrow 05:00: 17°, Clear, 10% chance of rain", for screen readers. */
@Composable
private fun Moment.describe(report: WeatherReport, unit: TemperatureUnit) = stringResource(
    R.string.moment,
    dayAndTime(report),
    formatTemperature(temperature, unit),
    stringResource(condition.label()),
    rainChance
)

/** What the ridge says at the chosen time, or how to choose one. */
@Composable
private fun Readout(report: WeatherReport, chosen: Moment?, onBackToNow: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp), verticalAlignment = Alignment.CenterVertically) {
        if (chosen == null) {
            Icon(Icons.Rounded.Swipe, contentDescription = null)
            Spacer(Modifier.width(12.dp))
            Text(stringResource(R.string.look_ahead_hint), style = MaterialTheme.typography.bodyLarge)
        } else {
            Text(
                text = stringResource(R.string.moment_rain, chosen.dayAndTime(report), chosen.rainChance),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onBackToNow) {
                Text(
                    stringResource(R.string.back_to_now),
                    color = Marigold,
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

@Composable
private fun Title(text: String) = Text(
    text = text,
    style = MaterialTheme.typography.titleLarge,
    modifier = Modifier.padding(top = 8.dp, bottom = 16.dp).semantics { heading() }
)

/** The days as small hills: the warmer the day, the taller the hill. */
@Composable
private fun Days(report: WeatherReport, unit: TemperatureUnit, palette: PaperPalette) {
    var selected by rememberSaveable(report.placeName, report.fetchedAt) { mutableIntStateOf(0) }
    val coldest = report.daily.minOf { it.high }
    val span = (report.daily.maxOf { it.high } - coldest).coerceAtLeast(6.0)
    val isLargeText = LocalDensity.current.fontScale > LARGE_TEXT

    Title(stringResource(R.string.next_days))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isLargeText) Modifier.horizontalScroll(rememberScrollState()) else Modifier)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        report.daily.forEachIndexed { index, day ->
            DayHill(
                name = day.name(report, "EEE"),
                day = day,
                rise = 36.dp * ((day.high - coldest) / span).toFloat(),
                isSelected = index == selected,
                unit = unit,
                palette = palette,
                onClick = { selected = index },
                modifier = if (isLargeText) Modifier.widthIn(min = 104.dp) else Modifier.weight(1f)
            )
        }
    }
    report.daily.getOrNull(selected)?.let { DayInWords(it, it.name(report, "EEEE"), unit) }
}

@Composable
private fun DailyForecast.name(report: WeatherReport, pattern: String) =
    if (isSameDay(time, report.fetchedAt, report.utcOffsetSeconds)) stringResource(R.string.today)
    else formatTime(time, report.utcOffsetSeconds, pattern)

@Composable
private fun DayHill(
    name: String,
    day: DailyForecast,
    rise: Dp,
    isSelected: Boolean,
    unit: TemperatureUnit,
    palette: PaperPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val color = if (isSelected) palette.ridge else lerp(palette.ground, palette.ridge, 0.35f)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(topStart = 40.dp, topEnd = 40.dp, bottomStart = 8.dp, bottomEnd = 8.dp))
            .background(color)
            .selectable(isSelected, role = Role.Tab, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        Icon(
            imageVector = day.condition.icon(),
            contentDescription = stringResource(day.condition.label()),
            tint = day.condition.tint(),
            modifier = Modifier.size(28.dp)
        )
        Text(formatTemperature(day.high, unit), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(rise))
        Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
        Box(
            Modifier.padding(top = 4.dp).fillMaxWidth().height(5.dp)
                .background(if (isSelected) Marigold else Color.Transparent)
        )
    }
}

@Composable
private fun DayInWords(day: DailyForecast, name: String, unit: TemperatureUnit) {
    val advice = day.advice()
    Column(
        modifier = Modifier.padding(vertical = 20.dp).semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text("$name: ${advice.headline()}", style = MaterialTheme.typography.titleLarge)
        Text(stringResource(advice.tip.label()), style = MaterialTheme.typography.bodyLarge)
        Text(
            text = stringResource(
                R.string.day_details,
                formatTemperature(day.low, unit), formatTemperature(day.high, unit), day.rainChance
            ),
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

@Composable
private fun Readings(report: WeatherReport, unit: TemperatureUnit) {
    val current = report.current
    val isMiles = unit == TemperatureUnit.Fahrenheit
    Title(stringResource(R.string.right_now))
    Reading(
        Icons.Rounded.Air,
        stringResource(R.string.wind),
        stringResource(current.windLevel.label()),
        stringResource(
            if (isMiles) R.string.miles_per_hour else R.string.kilometres_per_hour,
            windSpeed(current.windSpeed, unit)
        )
    )
    Reading(
        Icons.Rounded.WaterDrop,
        stringResource(R.string.humidity),
        stringResource(current.humidityLevel.label()),
        "${current.humidity}%"
    )
    current.visibilityLevel?.let { level ->
        Reading(
            Icons.Rounded.Visibility,
            stringResource(R.string.visibility),
            stringResource(level.label()),
            visibility(current, isMiles)
        )
    }
    Reading(
        Icons.Rounded.Compress,
        stringResource(R.string.pressure),
        stringResource(current.pressureLevel.label()),
        stringResource(R.string.hectopascals, current.pressure)
    )
    // Polar day and night have no sunrise or sunset.
    if (current.sunrise > 0 && current.sunset > current.sunrise) {
        val minutes = (current.sunset - current.sunrise) / 60
        Reading(
            Icons.Rounded.WbTwilight,
            stringResource(R.string.sunrise_and_sunset),
            stringResource(R.string.daylight_length, minutes / 60, minutes % 60),
            formatTime(current.sunrise, report.utcOffsetSeconds, "HH:mm") + " – " +
                formatTime(current.sunset, report.utcOffsetSeconds, "HH:mm")
        )
    }
}

@Composable
private fun visibility(current: CurrentWeather, isMiles: Boolean): String {
    val meters = current.visibilityMeters ?: 0
    return if (isMiles) stringResource(R.string.miles, (meters / 1609.34).roundToInt())
    else stringResource(R.string.kilometres, (meters / 1000.0).roundToInt())
}

/** One measurement and what it means. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Reading(icon: ImageVector, name: String, meaning: String, value: String) {
    HorizontalDivider(color = LocalContentColor.current.copy(alpha = 0.2f))
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(28.dp))
        Spacer(Modifier.width(16.dp))
        // The value moves to its own line when large text leaves too little room.
        FlowRow(
            Modifier.weight(1f),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.padding(end = 12.dp)) {
                Text(name, style = MaterialTheme.typography.titleMedium)
                Text(meaning, style = MaterialTheme.typography.bodyLarge)
            }
            Text(value, style = MaterialTheme.typography.titleLarge)
        }
    }
}
