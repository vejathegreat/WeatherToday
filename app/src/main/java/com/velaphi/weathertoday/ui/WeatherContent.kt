package com.velaphi.weathertoday.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.velaphi.weathertoday.R
import com.velaphi.weathertoday.domain.model.CurrentWeather
import com.velaphi.weathertoday.domain.model.DailyForecast
import com.velaphi.weathertoday.domain.model.HourlyForecast
import com.velaphi.weathertoday.domain.model.TemperatureUnit
import com.velaphi.weathertoday.domain.model.WeatherError
import com.velaphi.weathertoday.domain.model.WeatherReport
import com.velaphi.weathertoday.ui.theme.RainBlue
import com.velaphi.weathertoday.ui.theme.SunYellow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val CardShape = RoundedCornerShape(24.dp)
private val CardColor = Color.Black.copy(alpha = 0.18f)
private val Muted = Color.White.copy(alpha = 0.85f)

@Composable
fun WeatherContent(
    report: WeatherReport,
    unit: TemperatureUnit,
    error: WeatherError?,
    onErrorAction: () -> Unit,
    bottomPadding: Dp
) {
    Box(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .padding(horizontal = 16.dp)
                .padding(bottom = bottomPadding + 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (error != null) StaleBanner(report, error, onErrorAction)
            CurrentHeader(report, unit)
            if (report.hourly.isNotEmpty()) HourlyCard(report, unit)
            if (report.daily.isNotEmpty()) DailyCard(report, unit)
            SunCard(report)
            Details(report.current, unit)
        }
    }
}

@Composable
private fun StaleBanner(report: WeatherReport, error: WeatherError, onAction: () -> Unit) {
    val time = formatTime(report.fetchedAt, report.utcOffsetSeconds, "EEE HH:mm")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(Color.Black.copy(alpha = 0.35f))
            .clickable(onClick = onAction)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(error.title()), style = MaterialTheme.typography.titleSmall)
            Text(
                text = stringResource(R.string.showing_weather_from, time),
                style = MaterialTheme.typography.bodySmall,
                color = Muted
            )
        }
        Text(
            text = stringResource(
                if (error == WeatherError.PermissionRequired) R.string.allow_location
                else R.string.try_again
            ),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun CurrentHeader(report: WeatherReport, unit: TemperatureUnit) {
    val current = report.current
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = current.condition.icon(current.isNight),
            contentDescription = null,
            tint = current.condition.tint(current.isNight),
            modifier = Modifier.size(64.dp)
        )
        Text(
            text = formatTemperature(current.temperature, unit),
            fontSize = 104.sp,
            lineHeight = 112.sp,
            fontWeight = FontWeight.Thin
        )
        Text(
            text = current.description.ifEmpty { stringResource(current.condition.label()) },
            style = MaterialTheme.typography.titleLarge
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.feels_like, formatTemperature(current.feelsLike, unit)),
            style = MaterialTheme.typography.bodyLarge,
            color = Muted
        )
    }
}

@Composable
private fun WeatherCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier.clip(CardShape).background(CardColor).padding(vertical = 16.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = Muted,
            modifier = Modifier
                .padding(start = 20.dp, end = 20.dp, bottom = 12.dp)
                .semantics { heading() }
        )
        content()
    }
}

@Composable
private fun HourlyCard(report: WeatherReport, unit: TemperatureUnit) {
    WeatherCard(stringResource(R.string.next_24_hours), Modifier.fillMaxWidth()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp)
        ) {
            items(report.hourly) { hour -> HourItem(hour, report.utcOffsetSeconds, unit) }
        }
    }
}

@Composable
private fun HourItem(hour: HourlyForecast, utcOffset: Int, unit: TemperatureUnit) {
    Column(
        modifier = Modifier
            .widthIn(min = 64.dp)
            .padding(horizontal = 8.dp)
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(formatTime(hour.time, utcOffset, "HH:mm"), style = MaterialTheme.typography.bodyMedium)
        Icon(
            imageVector = hour.condition.icon(hour.isNight),
            contentDescription = stringResource(hour.condition.label()),
            tint = hour.condition.tint(hour.isNight)
        )
        Text(formatTemperature(hour.temperature, unit), style = MaterialTheme.typography.titleMedium)
        RainChance(hour.rainChance)
    }
}

/** Keeps its height when there is no rain, so that neighbours stay aligned. */
@Composable
private fun RainChance(percent: Int, modifier: Modifier = Modifier) {
    Text(
        text = if (percent > 0) "$percent%" else "",
        style = MaterialTheme.typography.labelMedium,
        color = RainBlue,
        textAlign = TextAlign.Center,
        modifier = modifier
    )
}

@Composable
private fun DailyCard(report: WeatherReport, unit: TemperatureUnit) {
    val coldest = report.daily.minOf { it.low }
    val warmest = report.daily.maxOf { it.high }
    WeatherCard(stringResource(R.string.next_5_days), Modifier.fillMaxWidth()) {
        report.daily.forEach { day ->
            val name = if (isSameDay(day.time, report.fetchedAt, report.utcOffsetSeconds)) {
                stringResource(R.string.today)
            } else {
                formatTime(day.time, report.utcOffsetSeconds, "EEE")
            }
            DayRow(name, day, coldest, warmest, unit)
        }
    }
}

@Composable
private fun DayRow(
    name: String,
    day: DailyForecast,
    coldest: Double,
    warmest: Double,
    unit: TemperatureUnit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, maxLines = 1)
        RainChance(day.rainChance, Modifier.widthIn(min = 40.dp))
        Icon(
            imageVector = day.condition.icon(),
            contentDescription = stringResource(day.condition.label()),
            tint = day.condition.tint()
        )
        Text(
            text = formatTemperature(day.low, unit),
            color = Muted,
            textAlign = TextAlign.End,
            modifier = Modifier.widthIn(min = 48.dp)
        )
        Spacer(Modifier.width(10.dp))
        TemperatureRange(day, coldest, warmest, Modifier.weight(1.2f))
        Text(
            text = formatTemperature(day.high, unit),
            textAlign = TextAlign.End,
            modifier = Modifier.widthIn(min = 44.dp)
        )
    }
}

/** Shows where a day's temperatures lie between the coldest and warmest of all days. */
@Composable
private fun TemperatureRange(
    day: DailyForecast,
    coldest: Double,
    warmest: Double,
    modifier: Modifier = Modifier
) {
    val span = (warmest - coldest).coerceAtLeast(1.0)
    val start = ((day.low - coldest) / span).toFloat()
    val end = ((day.high - coldest) / span).toFloat()
    Canvas(modifier.height(6.dp)) {
        val y = size.height / 2
        val inset = size.height / 2
        val width = size.width - size.height
        fun line(color: Color, from: Float, to: Float) = drawLine(
            color, Offset(inset + width * from, y), Offset(inset + width * to, y),
            strokeWidth = size.height, cap = StrokeCap.Round
        )
        line(Color.White.copy(alpha = 0.2f), 0f, 1f)
        line(SunYellow, start, end)
    }
}

@Composable
private fun SunCard(report: WeatherReport) {
    val current = report.current
    // Polar day and night have no sunrise or sunset.
    if (current.sunrise <= 0 || current.sunset <= current.sunrise) return
    val progress = (report.fetchedAt - current.sunrise).toFloat() / (current.sunset - current.sunrise)
    WeatherCard(stringResource(R.string.daylight), Modifier.fillMaxWidth()) {
        SunArc(
            progress = progress.takeIf { it in 0f..1f },
            modifier = Modifier.fillMaxWidth().height(110.dp).padding(horizontal = 40.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val offset = report.utcOffsetSeconds
            Text(stringResource(R.string.sunrise, formatTime(current.sunrise, offset, "HH:mm")))
            Text(stringResource(R.string.sunset, formatTime(current.sunset, offset, "HH:mm")))
        }
    }
}

/** The sun's way across the sky. [progress] is null while the sun is down. */
@Composable
private fun SunArc(progress: Float?, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val sunRadius = 9.dp.toPx()
        val radiusX = size.width / 2 - sunRadius
        val radiusY = size.height - 2 * sunRadius
        val center = Offset(size.width / 2, size.height - sunRadius)
        val topLeft = Offset(center.x - radiusX, center.y - radiusY)
        val arcSize = Size(radiusX * 2, radiusY * 2)
        val stroke = 3.dp.toPx()

        drawArc(
            color = Color.White.copy(alpha = 0.4f),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(
                width = stroke,
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(stroke, stroke * 3))
            )
        )
        if (progress != null) {
            drawArc(
                color = SunYellow,
                startAngle = 180f,
                sweepAngle = 180f * progress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            val angle = PI * (1 + progress)
            drawCircle(
                color = SunYellow,
                radius = sunRadius,
                center = Offset(
                    center.x + radiusX * cos(angle).toFloat(),
                    center.y + radiusY * sin(angle).toFloat()
                )
            )
        }
    }
}

@Composable
private fun Details(current: CurrentWeather, unit: TemperatureUnit) {
    val wind = windSpeed(current.windSpeed, unit)
    val windText = stringResource(
        if (unit == TemperatureUnit.Fahrenheit) R.string.miles_per_hour
        else R.string.kilometres_per_hour,
        wind
    )
    val visibility = current.visibilityMeters?.let {
        if (unit == TemperatureUnit.Fahrenheit) {
            stringResource(R.string.miles, (it / 1609.34).roundToInt())
        } else {
            stringResource(R.string.kilometres, (it / 1000.0).roundToInt())
        }
    } ?: stringResource(R.string.not_available)

    Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(12.dp)) {
        val tile = Modifier.weight(1f).fillMaxHeight()
        DetailTile(Icons.Rounded.Air, stringResource(R.string.wind), windText, tile)
        DetailTile(
            Icons.Rounded.WaterDrop, stringResource(R.string.humidity), "${current.humidity}%", tile
        )
    }
    Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(12.dp)) {
        val tile = Modifier.weight(1f).fillMaxHeight()
        DetailTile(Icons.Rounded.Visibility, stringResource(R.string.visibility), visibility, tile)
        DetailTile(
            Icons.Rounded.Compress,
            stringResource(R.string.pressure),
            stringResource(R.string.hectopascals, current.pressure),
            tile
        )
    }
}

@Composable
private fun DetailTile(icon: ImageVector, label: String, value: String, modifier: Modifier) {
    Column(
        modifier = modifier
            .clip(CardShape)
            .background(CardColor)
            .padding(20.dp)
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = Muted, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.titleSmall, color = Muted)
        }
        Text(value, style = MaterialTheme.typography.headlineSmall)
    }
}
