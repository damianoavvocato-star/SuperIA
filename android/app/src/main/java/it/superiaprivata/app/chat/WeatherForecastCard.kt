package it.superiaprivata.app.chat

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

data class WeatherHourlyPoint(
    val time: String,
    val temperatureC: Double?,
    val precipitationProbability: Int?
)

data class WeatherDailyPoint(
    val date: String,
    val minimumC: Double?,
    val maximumC: Double?,
    val precipitationProbability: Int?
)

data class WeatherForecastCardData(
    val city: String,
    val region: String,
    val country: String,
    val observedAt: String,
    val timezone: String,
    val temperatureC: Double?,
    val feelsLikeC: Double?,
    val weatherCode: Int,
    val humidityPercent: Int?,
    val precipitationMm: Double?,
    val windKmh: Double?,
    val gustsKmh: Double?,
    val hourly: List<WeatherHourlyPoint>,
    val daily: List<WeatherDailyPoint>
)

@Composable
fun WeatherForecastCard(data: WeatherForecastCardData, modifier: Modifier = Modifier) {
    val condition = weatherCondition(data.weatherCode)
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text("METEO IN TEMPO REALE", style = MaterialTheme.typography.labelMedium)
                    Text(
                        listOf(data.city, data.region, data.country).filter(String::isNotBlank).distinct().joinToString(", "),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text("${weatherEmoji(data.weatherCode)}  $condition", style = MaterialTheme.typography.bodyMedium)
                }
                Text(
                    data.temperatureC?.let { "${it.toInt()}°" } ?: "—",
                    style = MaterialTheme.typography.displaySmall
                )
            }
            Text(
                "Percepita ${formatTemp(data.feelsLikeC)}  ·  Umidità ${data.humidityPercent?.let { "$it%" } ?: "—"}  ·  Pioggia ${data.precipitationMm?.let { String.format(Locale.ROOT, "%.1f mm", it) } ?: "—"}",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                "Vento ${data.windKmh?.let { String.format(Locale.ROOT, "%.0f km/h", it) } ?: "—"}  ·  Raffiche ${data.gustsKmh?.let { String.format(Locale.ROOT, "%.0f km/h", it) } ?: "—"}",
                style = MaterialTheme.typography.bodySmall
            )
            if (data.hourly.isNotEmpty()) {
                Text("Prossime ore", style = MaterialTheme.typography.titleSmall)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    data.hourly.take(6).forEach { point ->
                        Column {
                            Text(point.time.substringAfter('T').take(5), style = MaterialTheme.typography.labelSmall)
                            Text(point.temperatureC?.let { "${it.toInt()}°" } ?: "—", style = MaterialTheme.typography.bodyMedium)
                            Text(point.precipitationProbability?.let { "$it%" } ?: "—", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            if (data.daily.isNotEmpty()) {
                Text("Andamento temperature · 7 giorni", style = MaterialTheme.typography.titleSmall)
                val values = data.daily.mapNotNull { it.maximumC }
                if (values.size >= 2) {
                    val low = values.minOrNull() ?: 0.0
                    val high = values.maxOrNull() ?: low + 1.0
                    Canvas(Modifier.fillMaxWidth().height(58.dp)) {
                        val span = max(1.0, high - low)
                        val points = values.mapIndexed { index, value ->
                            Offset(
                                x = if (values.size == 1) size.width / 2f else size.width * index / (values.size - 1),
                                y = size.height - ((value - low) / span * (size.height - 12.dp.toPx())).toFloat() - 6.dp.toPx()
                            )
                        }
                        for (index in 0 until points.lastIndex) {
                            drawLine(
                                color = MaterialTheme.colorScheme.primary,
                                start = points[index],
                                end = points[index + 1],
                                strokeWidth = 3.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                        points.forEach { point ->
                            drawCircle(MaterialTheme.colorScheme.primary, radius = 4.dp.toPx(), center = point)
                        }
                    }
                }
                data.daily.take(7).forEach { day ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(day.date, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Text(
                            "${day.minimumC?.let { "${it.toInt()}°" } ?: "—"} / ${day.maximumC?.let { "${it.toInt()}°" } ?: "—"}   ·   pioggia ${day.precipitationProbability?.let { "$it%" } ?: "—"}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            Spacer(Modifier.height(1.dp))
            Text(
                "Rilevazione: ${data.observedAt} · ${data.timezone} · Fonte: Open-Meteo",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
        }
    }
}

private fun formatTemp(value: Double?): String =
    value?.let { String.format(Locale.ROOT, "%.1f °C", it) } ?: "—"

private fun weatherCondition(code: Int): String = when (code) {
    0 -> "Sereno"; 1 -> "Prevalentemente sereno"; 2 -> "Parzialmente nuvoloso"; 3 -> "Coperto"
    45, 48 -> "Nebbia"; 51, 53, 55 -> "Pioviggine"; 56, 57 -> "Pioviggine gelata"
    61, 63, 65 -> "Pioggia"; 66, 67 -> "Pioggia gelata"; 71, 73, 75, 77 -> "Neve"
    80, 81, 82 -> "Rovesci"; 85, 86 -> "Rovesci di neve"; 95, 96, 99 -> "Temporale"
    else -> "Condizioni variabili"
}

private fun weatherEmoji(code: Int): String = when (code) {
    0 -> "☀️"; 1, 2 -> "🌤️"; 3 -> "☁️"; 45, 48 -> "🌫️"
    51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> "🌧️"
    71, 73, 75, 77, 85, 86 -> "❄️"; 95, 96, 99 -> "⛈️"
    else -> "🌡️"
}
