package com.joy.nimbus.data

import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

// ---------------------------------------------------------------------------
// Models
// ---------------------------------------------------------------------------

data class Place(
    val name: String,
    val admin: String = "",
    val country: String = "",
    val latitude: Double,
    val longitude: Double,
) {
    val subtitle: String
        get() = listOf(admin, country).filter { it.isNotBlank() && it != name }
            .distinct().joinToString(", ")

    companion object {
        /** Joy's home city — used until location or a search picks another. */
        val DHAKA = Place("Dhaka", "Dhaka Division", "Bangladesh", 23.8103, 90.4125)
    }
}

enum class Condition {
    CLEAR, MAINLY_CLEAR, PARTLY_CLOUDY, OVERCAST, FOG,
    DRIZZLE, RAIN, HEAVY_RAIN, FREEZING_RAIN, SNOW, THUNDERSTORM, HAIL
}

fun conditionFor(code: Int): Condition = when (code) {
    0 -> Condition.CLEAR
    1 -> Condition.MAINLY_CLEAR
    2 -> Condition.PARTLY_CLOUDY
    3 -> Condition.OVERCAST
    45, 48 -> Condition.FOG
    51, 53, 55 -> Condition.DRIZZLE
    56, 57, 66, 67 -> Condition.FREEZING_RAIN
    61, 63, 80, 81 -> Condition.RAIN
    65, 82 -> Condition.HEAVY_RAIN
    71, 73, 75, 77, 85, 86 -> Condition.SNOW
    95 -> Condition.THUNDERSTORM
    96, 99 -> Condition.HAIL
    else -> Condition.PARTLY_CLOUDY
}

fun conditionLabel(code: Int): String = when (code) {
    0 -> "Clear sky"
    1 -> "Mainly clear"
    2 -> "Partly cloudy"
    3 -> "Overcast"
    45 -> "Foggy"
    48 -> "Rime fog"
    51 -> "Light drizzle"
    53 -> "Drizzle"
    55 -> "Dense drizzle"
    56, 57 -> "Freezing drizzle"
    61 -> "Light rain"
    63 -> "Rain"
    65 -> "Heavy rain"
    66, 67 -> "Freezing rain"
    71 -> "Light snow"
    73 -> "Snow"
    75 -> "Heavy snow"
    77 -> "Snow grains"
    80 -> "Light showers"
    81 -> "Rain showers"
    82 -> "Violent showers"
    85, 86 -> "Snow showers"
    95 -> "Thunderstorm"
    96, 99 -> "Thunderstorm with hail"
    else -> "Partly cloudy"
}

data class CurrentWeather(
    val time: LocalDateTime,
    val temperature: Double,
    val feelsLike: Double,
    val humidity: Int,
    val isDay: Boolean,
    val precipitation: Double,
    val weatherCode: Int,
    val cloudCover: Int,
    val pressure: Double,
    val windSpeed: Double,
    val windDirection: Int,
    val windGusts: Double,
    val dewPoint: Double,
    val uvIndex: Double,
    val visibilityKm: Double,
) {
    val condition: Condition get() = conditionFor(weatherCode)
    val label: String get() = conditionLabel(weatherCode)
}

data class HourPoint(
    val time: LocalDateTime,
    val temperature: Double,
    val feelsLike: Double,
    val weatherCode: Int,
    val isDay: Boolean,
    val precipProbability: Int,
    val precipitation: Double,
    val uvIndex: Double,
    val windSpeed: Double,
    val humidity: Int,
)

data class DayPoint(
    val date: LocalDate,
    val weatherCode: Int,
    val tempMax: Double,
    val tempMin: Double,
    val feelsMax: Double,
    val feelsMin: Double,
    val sunrise: LocalDateTime?,
    val sunset: LocalDateTime?,
    val uvMax: Double,
    val precipSum: Double,
    val precipProbabilityMax: Int,
    val windMax: Double,
    val gustMax: Double,
    val windDirection: Int,
) {
    val label: String get() = conditionLabel(weatherCode)
}

data class AirQuality(
    val usAqi: Int,
    val pm25: Double,
    val pm10: Double,
    val ozone: Double,
    val nitrogenDioxide: Double,
    val carbonMonoxide: Double,
    val sulphurDioxide: Double,
)

data class WeatherData(
    val place: Place,
    val current: CurrentWeather,
    val next24Hours: List<HourPoint>,
    val hourlyAll: List<HourPoint>,
    val daily: List<DayPoint>,
    val air: AirQuality?,
    val timezone: String,
    val fetchedAtMillis: Long,
) {
    val today: DayPoint? get() = daily.firstOrNull()
}

// ---------------------------------------------------------------------------
// Formatting helpers
// ---------------------------------------------------------------------------

enum class TempUnit { CELSIUS, FAHRENHEIT }

fun formatTemp(celsius: Double, unit: TempUnit, withUnit: Boolean = false): String {
    if (celsius.isNaN()) return "--"
    val v = if (unit == TempUnit.FAHRENHEIT) celsius * 9.0 / 5.0 + 32 else celsius
    val suffix = when {
        !withUnit -> "°"
        unit == TempUnit.FAHRENHEIT -> "°F"
        else -> "°C"
    }
    return "${v.roundToInt()}$suffix"
}

fun compass(degrees: Int): String {
    val dirs = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    return dirs[(((degrees % 360) + 360) % 360 + 22) / 45 % 8]
}

fun uvLabel(uv: Double): String = when {
    uv.isNaN() -> "--"
    uv < 3 -> "Low"
    uv < 6 -> "Moderate"
    uv < 8 -> "High"
    uv < 11 -> "Very high"
    else -> "Extreme"
}

fun aqiLabel(aqi: Int): String = when {
    aqi <= 50 -> "Good"
    aqi <= 100 -> "Moderate"
    aqi <= 150 -> "Unhealthy for sensitive groups"
    aqi <= 200 -> "Unhealthy"
    aqi <= 300 -> "Very unhealthy"
    else -> "Hazardous"
}

fun humidityLabel(h: Int): String = when {
    h < 30 -> "Dry air"
    h < 60 -> "Comfortable"
    h < 75 -> "Humid"
    else -> "Very humid"
}

fun pressureLabel(p: Double): String = when {
    p.isNaN() -> "--"
    p < 1000 -> "Low — unsettled weather likely"
    p < 1013 -> "Slightly low"
    p <= 1022 -> "Normal"
    else -> "High — settled, fair weather"
}

fun visibilityLabel(km: Double): String = when {
    km.isNaN() -> "--"
    km < 1 -> "Very poor — fog or heavy rain"
    km < 4 -> "Poor"
    km < 10 -> "Moderate"
    km < 20 -> "Good"
    else -> "Crystal clear"
}

fun windLabel(kmh: Double): String = when {
    kmh < 2 -> "Calm"
    kmh < 12 -> "Light breeze"
    kmh < 29 -> "Gentle breeze"
    kmh < 50 -> "Fresh breeze"
    kmh < 75 -> "Strong wind"
    else -> "Storm force"
}

private val hourFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("h a")
private val timeFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a")
private val dayFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE")
private val dateFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, d MMM")

fun formatHour(t: LocalDateTime): String = t.format(hourFmt)
fun formatTime(t: LocalDateTime): String = t.format(timeFmt)
fun formatDay(d: LocalDate): String = d.format(dayFmt)
fun formatDate(d: LocalDate): String = d.format(dateFmt)

// ---------------------------------------------------------------------------
// Open-Meteo API (free, no key, no signup) — https://open-meteo.com
// ---------------------------------------------------------------------------

data class FetchResult(
    val data: WeatherData,
    val forecastJson: String,
    val airJson: String?,
)

object WeatherApi {

    private fun httpGet(url: String): String {
        var lastError: Exception? = null
        repeat(3) { attempt ->
            try {
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 12_000
                    readTimeout = 15_000
                    requestMethod = "GET"
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", "NimbusWeather/1.0 (Android)")
                }
                try {
                    val code = conn.responseCode
                    val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                    val body = BufferedReader(InputStreamReader(stream, "UTF-8")).use { it.readText() }
                    if (code in 200..299) return body
                    throw IllegalStateException("Weather service returned $code")
                } finally {
                    conn.disconnect()
                }
            } catch (e: Exception) {
                lastError = e
                if (attempt < 2) Thread.sleep(600L * (attempt + 1))
            }
        }
        throw lastError ?: IllegalStateException("Network error")
    }

    fun fetch(place: Place): FetchResult {
        val lat = place.latitude
        val lon = place.longitude
        val forecastUrl = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=$lat&longitude=$lon" +
            "&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day," +
            "precipitation,weather_code,cloud_cover,pressure_msl,wind_speed_10m," +
            "wind_direction_10m,wind_gusts_10m" +
            "&hourly=temperature_2m,relative_humidity_2m,dew_point_2m,apparent_temperature," +
            "precipitation_probability,precipitation,weather_code,visibility,wind_speed_10m," +
            "uv_index,is_day" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min,apparent_temperature_max," +
            "apparent_temperature_min,sunrise,sunset,uv_index_max,precipitation_sum," +
            "precipitation_probability_max,wind_speed_10m_max,wind_gusts_10m_max," +
            "wind_direction_10m_dominant" +
            "&timezone=auto&forecast_days=16"
        val airUrl = "https://air-quality-api.open-meteo.com/v1/air-quality" +
            "?latitude=$lat&longitude=$lon" +
            "&current=us_aqi,pm2_5,pm10,ozone,nitrogen_dioxide,carbon_monoxide,sulphur_dioxide" +
            "&timezone=auto"

        val forecastJson = httpGet(forecastUrl)
        val airJson = try { httpGet(airUrl) } catch (e: Exception) { null }
        return FetchResult(parse(place, forecastJson, airJson), forecastJson, airJson)
    }

    fun searchCities(query: String): List<Place> {
        val q = URLEncoder.encode(query.trim(), "UTF-8")
        val json = httpGet(
            "https://geocoding-api.open-meteo.com/v1/search?name=$q&count=12&language=en&format=json"
        )
        val results = JSONObject(json).optJSONArray("results") ?: return emptyList()
        val places = mutableListOf<Place>()
        for (i in 0 until results.length()) {
            val r = results.getJSONObject(i)
            places += Place(
                name = r.optString("name"),
                admin = r.optString("admin1"),
                country = r.optString("country"),
                latitude = r.optDouble("latitude"),
                longitude = r.optDouble("longitude"),
            )
        }
        return places
    }

    // -- parsing ------------------------------------------------------------

    private fun JSONArray.doubles(): List<Double> =
        List(length()) { i -> if (isNull(i)) Double.NaN else optDouble(i, Double.NaN) }

    private fun JSONArray.ints(): List<Int> =
        List(length()) { i -> if (isNull(i)) 0 else optInt(i, 0) }

    private fun JSONArray.strings(): List<String> =
        List(length()) { i -> if (isNull(i)) "" else optString(i, "") }

    private fun parseTime(s: String): LocalDateTime? =
        try { LocalDateTime.parse(s) } catch (e: Exception) { null }

    fun parse(place: Place, forecastJson: String, airJson: String?): WeatherData {
        val root = JSONObject(forecastJson)
        val cur = root.getJSONObject("current")
        val hourly = root.getJSONObject("hourly")
        val daily = root.getJSONObject("daily")

        val hTimes = hourly.getJSONArray("time").strings().map { parseTime(it) }
        val hTemp = hourly.getJSONArray("temperature_2m").doubles()
        val hFeels = hourly.getJSONArray("apparent_temperature").doubles()
        val hCode = hourly.getJSONArray("weather_code").ints()
        val hDay = hourly.getJSONArray("is_day").ints()
        val hProb = hourly.optJSONArray("precipitation_probability")?.ints()
            ?: List(hTimes.size) { 0 }
        val hPrecip = hourly.getJSONArray("precipitation").doubles()
        val hUv = hourly.optJSONArray("uv_index")?.doubles() ?: List(hTimes.size) { Double.NaN }
        val hWind = hourly.getJSONArray("wind_speed_10m").doubles()
        val hHum = hourly.getJSONArray("relative_humidity_2m").ints()
        val hDew = hourly.getJSONArray("dew_point_2m").doubles()
        val hVis = hourly.optJSONArray("visibility")?.doubles() ?: List(hTimes.size) { Double.NaN }

        val hours = hTimes.indices.mapNotNull { i ->
            val t = hTimes[i] ?: return@mapNotNull null
            // Open-Meteo returns nulls past the model horizon for some
            // locations (e.g. London) — never let NaN reach the UI.
            if (hTemp.getOrElse(i) { Double.NaN }.isNaN()) return@mapNotNull null
            HourPoint(
                time = t,
                temperature = hTemp.getOrElse(i) { Double.NaN },
                feelsLike = hFeels.getOrElse(i) { Double.NaN },
                weatherCode = hCode.getOrElse(i) { 0 },
                isDay = hDay.getOrElse(i) { 1 } == 1,
                precipProbability = hProb.getOrElse(i) { 0 },
                precipitation = hPrecip.getOrElse(i) { 0.0 },
                uvIndex = hUv.getOrElse(i) { Double.NaN },
                windSpeed = hWind.getOrElse(i) { Double.NaN },
                humidity = hHum.getOrElse(i) { 0 },
            )
        }

        val currentTime = parseTime(cur.optString("time")) ?: LocalDateTime.now()
        val currentHourIndex = hours.indexOfLast { !it.time.isAfter(currentTime) }
            .coerceAtLeast(0)
        val next24 = hours.drop(currentHourIndex).take(25)

        val current = CurrentWeather(
            time = currentTime,
            temperature = cur.optDouble("temperature_2m", Double.NaN),
            feelsLike = cur.optDouble("apparent_temperature", Double.NaN),
            humidity = cur.optInt("relative_humidity_2m", 0),
            isDay = cur.optInt("is_day", 1) == 1,
            precipitation = cur.optDouble("precipitation", 0.0),
            weatherCode = cur.optInt("weather_code", 0),
            cloudCover = cur.optInt("cloud_cover", 0),
            pressure = cur.optDouble("pressure_msl", Double.NaN),
            windSpeed = cur.optDouble("wind_speed_10m", Double.NaN),
            windDirection = cur.optInt("wind_direction_10m", 0),
            windGusts = cur.optDouble("wind_gusts_10m", Double.NaN),
            dewPoint = hDew.getOrElse(currentHourIndex) { Double.NaN },
            uvIndex = hUv.getOrElse(currentHourIndex) { Double.NaN },
            visibilityKm = (hVis.getOrElse(currentHourIndex) { Double.NaN }) / 1000.0,
        )

        val dDates = daily.getJSONArray("time").strings()
        val dCode = daily.getJSONArray("weather_code").ints()
        val dMax = daily.getJSONArray("temperature_2m_max").doubles()
        val dMin = daily.getJSONArray("temperature_2m_min").doubles()
        val dFeelsMax = daily.getJSONArray("apparent_temperature_max").doubles()
        val dFeelsMin = daily.getJSONArray("apparent_temperature_min").doubles()
        val dSunrise = daily.getJSONArray("sunrise").strings()
        val dSunset = daily.getJSONArray("sunset").strings()
        val dUv = daily.optJSONArray("uv_index_max")?.doubles() ?: List(dDates.size) { Double.NaN }
        val dPrecip = daily.getJSONArray("precipitation_sum").doubles()
        val dProb = daily.optJSONArray("precipitation_probability_max")?.ints()
            ?: List(dDates.size) { 0 }
        val dWind = daily.getJSONArray("wind_speed_10m_max").doubles()
        val dGust = daily.getJSONArray("wind_gusts_10m_max").doubles()
        val dDir = daily.getJSONArray("wind_direction_10m_dominant").ints()

        val days = dDates.indices.mapNotNull { i ->
            val date = try { LocalDate.parse(dDates[i]) } catch (e: Exception) { return@mapNotNull null }
            if (dMax.getOrElse(i) { Double.NaN }.isNaN() ||
                dMin.getOrElse(i) { Double.NaN }.isNaN()
            ) {
                return@mapNotNull null
            }
            DayPoint(
                date = date,
                weatherCode = dCode.getOrElse(i) { 0 },
                tempMax = dMax.getOrElse(i) { Double.NaN },
                tempMin = dMin.getOrElse(i) { Double.NaN },
                feelsMax = dFeelsMax.getOrElse(i) { Double.NaN },
                feelsMin = dFeelsMin.getOrElse(i) { Double.NaN },
                sunrise = dSunrise.getOrNull(i)?.let { parseTime(it) },
                sunset = dSunset.getOrNull(i)?.let { parseTime(it) },
                uvMax = dUv.getOrElse(i) { Double.NaN },
                precipSum = dPrecip.getOrElse(i) { 0.0 },
                precipProbabilityMax = dProb.getOrElse(i) { 0 },
                windMax = dWind.getOrElse(i) { Double.NaN },
                gustMax = dGust.getOrElse(i) { Double.NaN },
                windDirection = dDir.getOrElse(i) { 0 },
            )
        }

        val air = airJson?.let {
            try {
                val a = JSONObject(it).getJSONObject("current")
                AirQuality(
                    usAqi = a.optInt("us_aqi", 0),
                    pm25 = a.optDouble("pm2_5", Double.NaN),
                    pm10 = a.optDouble("pm10", Double.NaN),
                    ozone = a.optDouble("ozone", Double.NaN),
                    nitrogenDioxide = a.optDouble("nitrogen_dioxide", Double.NaN),
                    carbonMonoxide = a.optDouble("carbon_monoxide", Double.NaN),
                    sulphurDioxide = a.optDouble("sulphur_dioxide", Double.NaN),
                )
            } catch (e: Exception) {
                null
            }
        }

        return WeatherData(
            place = place,
            current = current,
            next24Hours = next24,
            hourlyAll = hours,
            daily = days,
            air = air,
            timezone = root.optString("timezone", ""),
            fetchedAtMillis = System.currentTimeMillis(),
        )
    }
}
