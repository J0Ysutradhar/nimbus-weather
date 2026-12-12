package com.joy.nimbus.data

import kotlin.math.roundToInt

enum class AlertSeverity { INFO, WARNING, SEVERE }

data class WeatherAlert(
    val key: String,
    val severity: AlertSeverity,
    val title: String,
    val body: String,
)

/**
 * Decides what counts as a "significant" weather update worth interrupting
 * the user for. Used both for the in-app banner and background notifications,
 * so the two never disagree.
 */
object Alerts {

    fun evaluate(data: WeatherData): List<WeatherAlert> {
        val alerts = mutableListOf<WeatherAlert>()
        val place = data.place.name
        val cur = data.current
        val next6 = data.next24Hours.take(7)
        val next12 = data.next24Hours.take(13)
        val today = data.today
        val tomorrow = data.daily.getOrNull(1)

        // Thunderstorms / hail — now or in the next 12 hours
        val stormHour = next12.firstOrNull {
            conditionFor(it.weatherCode) == Condition.THUNDERSTORM ||
                conditionFor(it.weatherCode) == Condition.HAIL
        }
        if (stormHour != null) {
            val whenText = if (stormHour.time.hour == cur.time.hour) "now"
                else "around ${formatHour(stormHour.time)}"
            alerts += WeatherAlert(
                key = "storm-${stormHour.time.toLocalDate()}-${stormHour.time.hour / 6}",
                severity = AlertSeverity.SEVERE,
                title = "Thunderstorm expected in $place",
                body = "Storms are forecast $whenText. Gusts up to " +
                    "${(today?.gustMax ?: cur.windGusts).roundToInt()} km/h possible — " +
                    "stay indoors and avoid open areas.",
            )
        }

        // Heavy rain soon
        val rainHour = next6.firstOrNull { it.precipProbability >= 80 && it.precipitation >= 1.0 }
        val heavyToday = (today?.precipSum ?: 0.0) >= 20.0
        if (rainHour != null || heavyToday) {
            alerts += WeatherAlert(
                key = "rain-${cur.time.toLocalDate()}-${cur.time.hour / 6}",
                severity = if (heavyToday) AlertSeverity.WARNING else AlertSeverity.INFO,
                title = "Heavy rain likely in $place",
                body = when {
                    heavyToday -> "About ${today!!.precipSum.roundToInt()} mm of rain is expected today. " +
                        "Carry an umbrella and expect slow traffic."
                    else -> "${rainHour!!.precipProbability}% chance of rain around " +
                        "${formatHour(rainHour.time)}. Take an umbrella."
                },
            )
        }

        // Dangerous wind
        val gust = maxOf(cur.windGusts, today?.gustMax ?: 0.0)
        if (gust >= 60) {
            alerts += WeatherAlert(
                key = "wind-${cur.time.toLocalDate()}",
                severity = AlertSeverity.WARNING,
                title = "Strong winds in $place",
                body = "Gusts up to ${gust.roundToInt()} km/h today. Secure loose objects " +
                    "and take care on the road.",
            )
        }

        // Extreme heat / cold
        val tMax = today?.tempMax ?: cur.temperature
        val tMin = today?.tempMin ?: cur.temperature
        if (tMax >= 38) {
            alerts += WeatherAlert(
                key = "heat-${cur.time.toLocalDate()}",
                severity = AlertSeverity.WARNING,
                title = "Extreme heat in $place",
                body = "High of ${tMax.roundToInt()}°C today, feeling like " +
                    "${(today?.feelsMax ?: tMax).roundToInt()}°C. Stay hydrated and avoid midday sun.",
            )
        } else if (tMin <= 8) {
            alerts += WeatherAlert(
                key = "cold-${cur.time.toLocalDate()}",
                severity = AlertSeverity.INFO,
                title = "Cold night in $place",
                body = "Temperatures drop to ${tMin.roundToInt()}°C tonight. Dress warmly.",
            )
        }

        // Big temperature swing tomorrow
        if (today != null && tomorrow != null) {
            val swing = tomorrow.tempMax - today.tempMax
            if (swing <= -6) {
                alerts += WeatherAlert(
                    key = "drop-${tomorrow.date}",
                    severity = AlertSeverity.INFO,
                    title = "Much cooler tomorrow in $place",
                    body = "Tomorrow's high is ${tomorrow.tempMax.roundToInt()}°C, " +
                        "${(-swing).roundToInt()}° cooler than today.",
                )
            } else if (swing >= 6) {
                alerts += WeatherAlert(
                    key = "rise-${tomorrow.date}",
                    severity = AlertSeverity.INFO,
                    title = "Much warmer tomorrow in $place",
                    body = "Tomorrow's high is ${tomorrow.tempMax.roundToInt()}°C, " +
                        "${swing.roundToInt()}° warmer than today.",
                )
            }
        }

        // Air quality
        val aqi = data.air?.usAqi ?: 0
        if (aqi >= 150) {
            alerts += WeatherAlert(
                key = "aqi-${cur.time.toLocalDate()}-${cur.time.hour / 12}",
                severity = if (aqi >= 200) AlertSeverity.WARNING else AlertSeverity.INFO,
                title = "Air quality is ${aqiLabel(aqi).lowercase()} in $place",
                body = "US AQI is $aqi (PM2.5 ${data.air?.pm25?.roundToInt() ?: "--"} µg/m³). " +
                    "Consider a mask outdoors and keep windows closed.",
            )
        }

        // Very high UV
        val uv = today?.uvMax ?: cur.uvIndex
        if (uv >= 9 && cur.isDay) {
            alerts += WeatherAlert(
                key = "uv-${cur.time.toLocalDate()}",
                severity = AlertSeverity.INFO,
                title = "Very high UV in $place",
                body = "UV index peaks at ${uv.roundToInt()} today. Use sunscreen and shade at midday.",
            )
        }

        // Dense fog
        if (cur.visibilityKm in 0.0..0.8) {
            alerts += WeatherAlert(
                key = "fog-${cur.time.toLocalDate()}-${cur.time.hour / 6}",
                severity = AlertSeverity.WARNING,
                title = "Dense fog in $place",
                body = "Visibility is under 1 km. Drive slowly with fog lights on.",
            )
        }

        return alerts.sortedByDescending { it.severity.ordinal }
    }
}
