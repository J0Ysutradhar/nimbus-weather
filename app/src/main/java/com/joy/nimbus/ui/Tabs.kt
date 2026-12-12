package com.joy.nimbus.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.joy.nimbus.UiState
import com.joy.nimbus.data.Alerts
import com.joy.nimbus.data.TempUnit
import com.joy.nimbus.data.WeatherData
import com.joy.nimbus.data.aqiLabel
import com.joy.nimbus.data.compass
import com.joy.nimbus.data.formatHour
import com.joy.nimbus.data.formatTemp
import com.joy.nimbus.data.formatTime
import com.joy.nimbus.data.humidityLabel
import com.joy.nimbus.data.uvLabel
import com.joy.nimbus.data.windLabel
import dev.chrisbanes.haze.HazeState
import kotlin.math.roundToInt

enum class NimbusTab(val label: String) {
    TODAY("Today"),
    HOURLY("Hourly"),
    DAYS("Days"),
    AIR("Air"),
}

private fun tabIcon(tab: NimbusTab, isDay: Boolean): ImageVector = when (tab) {
    NimbusTab.TODAY -> if (isDay) Icons.Filled.WbSunny else Icons.Filled.NightsStay
    NimbusTab.HOURLY -> Icons.Filled.Schedule
    NimbusTab.DAYS -> Icons.Filled.CalendarMonth
    NimbusTab.AIR -> Icons.Filled.Air
}

/**
 * iOS-26-style floating liquid-glass tab bar: a blurred pill hovering above
 * the content, the selected tab swelling into an accent capsule with its
 * label, everything spring-animated.
 */
@Composable
fun FloatingTabBar(
    selected: NimbusTab,
    palette: SkyPalette,
    hazeState: HazeState,
    isDay: Boolean,
    onSelect: (NimbusTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    Box(
        modifier
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .widthIn(max = 540.dp)
            .fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        GlassCard(
            palette, hazeState,
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 34.dp,
            contentPadding = 6.dp,
        ) {
            Row(Modifier.fillMaxWidth()) {
                NimbusTab.entries.forEach { tab ->
                    val isSelected = tab == selected
                    val background by animateColorAsState(
                        targetValue = if (isSelected) {
                            palette.accent.copy(alpha = if (palette.dark) 0.92f else 1f)
                        } else {
                            Color.Transparent
                        },
                        animationSpec = spring(
                            dampingRatio = 0.82f,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                        label = "tabBackground",
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.12f else 1f,
                        animationSpec = spring(
                            dampingRatio = 0.55f,
                            stiffness = Spring.StiffnessMedium,
                        ),
                        label = "tabIconScale",
                    )
                    val contentColor = if (isSelected) {
                        if (palette.dark) Color(0xFF1A1206) else Color.White
                    } else {
                        palette.onSkyMuted
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .height(58.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .background(background)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {
                                if (!isSelected) {
                                    haptics.performHapticFeedback(
                                        HapticFeedbackType.TextHandleMove
                                    )
                                    onSelect(tab)
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                tabIcon(tab, isDay),
                                contentDescription = tab.label,
                                tint = contentColor,
                                modifier = Modifier
                                    .size(23.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    },
                            )
                            AnimatedVisibility(
                                visible = isSelected,
                                enter = fadeIn() + expandVertically(
                                    spring(
                                        dampingRatio = 0.8f,
                                        stiffness = Spring.StiffnessMediumLow,
                                    )
                                ),
                                exit = fadeOut() + shrinkVertically(),
                            ) {
                                Text(
                                    tab.label,
                                    color = contentColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.2.sp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Pages
// ---------------------------------------------------------------------------

@Composable
private fun PageColumn(content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
            contentPadding = PaddingValues(
                start = 18.dp, end = 18.dp, top = 6.dp, bottom = 128.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content,
        )
    }
}

@Composable
fun LargeTitle(title: String, subtitle: String, palette: SkyPalette) {
    Column(Modifier.padding(start = 4.dp, top = 4.dp, bottom = 2.dp)) {
        Text(
            title,
            color = palette.onSky,
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.6).sp,
        )
        Text(subtitle, color = palette.onSkyMuted, fontSize = 14.5.sp)
    }
}

@Composable
fun TodayPage(
    data: WeatherData,
    state: UiState,
    palette: SkyPalette,
    hazeState: HazeState,
    unit: TempUnit,
) {
    PageColumn {
        item { RiseIn(30) { HeroCard(data, palette, hazeState, unit) } }
        val alerts = Alerts.evaluate(data)
        if (alerts.isNotEmpty()) {
            item { RiseIn(80) { AlertBanner(alerts.first(), palette, hazeState) } }
        }
        if (state.error != null) {
            item {
                Text(
                    state.error,
                    color = palette.onSkyMuted, fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
            }
        }
        item { RiseIn(130) { HourlyCard(data, palette, hazeState, unit) } }
        item { RiseIn(180) { DetailsSection(data, palette, hazeState, unit) } }
        item {
            Column(
                Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "Updated ${formatTime(data.current.time)} · " +
                        data.timezone.replace('_', ' '),
                    color = palette.onSkyFaint, fontSize = 12.sp,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    "Weather & air data by Open-Meteo · Nimbus Weather",
                    color = palette.onSkyFaint, fontSize = 12.sp,
                )
            }
        }
    }
}

@Composable
fun HourlyPage(
    data: WeatherData,
    palette: SkyPalette,
    hazeState: HazeState,
    unit: TempUnit,
) {
    PageColumn {
        item {
            RiseIn(30) {
                LargeTitle(
                    "Hourly",
                    "Next 24 hours in ${data.place.name}",
                    palette,
                )
            }
        }
        item { RiseIn(80) { HourlyCard(data, palette, hazeState, unit) } }
        item {
            RiseIn(130) {
                Column {
                    SectionTitle("Hour by hour", palette)
                    GlassCard(palette, hazeState, Modifier.fillMaxWidth(), contentPadding = 18.dp) {
                        Column {
                            data.next24Hours.forEachIndexed { index, hour ->
                                Row(
                                    Modifier.fillMaxWidth().padding(vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        if (index == 0) "Now" else formatHour(hour.time),
                                        color = if (index == 0) palette.accent else palette.onSky,
                                        fontSize = 14.5.sp,
                                        fontWeight = if (index == 0) {
                                            FontWeight.Bold
                                        } else {
                                            FontWeight.Medium
                                        },
                                        modifier = Modifier.width(58.dp),
                                    )
                                    ConditionIcon(
                                        hour.weatherCode, hour.isDay, palette, size = 24.dp,
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            formatTemp(hour.temperature, unit),
                                            color = palette.onSky, fontSize = 16.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            "Feels ${formatTemp(hour.feelsLike, unit)}",
                                            color = palette.onSkyFaint, fontSize = 12.sp,
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Filled.WaterDrop, null,
                                                tint = Color(0xFF4FA8D8),
                                                modifier = Modifier.size(12.dp),
                                            )
                                            Spacer(Modifier.width(3.dp))
                                            Text(
                                                "${hour.precipProbability}%",
                                                color = if (hour.precipProbability >= 40) {
                                                    Color(0xFF4FA8D8)
                                                } else {
                                                    palette.onSkyMuted
                                                },
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium,
                                            )
                                        }
                                        Text(
                                            "${hour.windSpeed.roundToInt()} km/h · ${hour.humidity}%",
                                            color = palette.onSkyFaint, fontSize = 12.sp,
                                        )
                                    }
                                }
                                if (index < data.next24Hours.lastIndex) {
                                    HorizontalDivider(color = palette.onSky.copy(alpha = 0.08f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DaysPage(
    data: WeatherData,
    palette: SkyPalette,
    hazeState: HazeState,
    unit: TempUnit,
) {
    PageColumn {
        item {
            RiseIn(30) {
                LargeTitle(
                    "${data.daily.size}-Day Forecast",
                    "Tap a day for sunrise, UV, rain and wind detail",
                    palette,
                )
            }
        }
        item {
            RiseIn(80) {
                DailyCard(data, palette, hazeState, unit, initiallyExpanded = true)
            }
        }
        data.daily.getOrNull(1)?.let { tomorrow ->
            item {
                RiseIn(130) {
                    GlassCard(palette, hazeState, Modifier.fillMaxWidth(), contentPadding = 20.dp) {
                        Column {
                            Text(
                                "TOMORROW IN ${data.place.name.uppercase()}",
                                color = palette.onSkyFaint, fontSize = 11.sp,
                                fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp,
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ConditionIcon(tomorrow.weatherCode, true, palette, size = 44.dp)
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        tomorrow.label,
                                        color = palette.onSky, fontSize = 19.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        "H ${formatTemp(tomorrow.tempMax, unit)} · " +
                                            "L ${formatTemp(tomorrow.tempMin, unit)} · " +
                                            "${tomorrow.precipProbabilityMax}% rain",
                                        color = palette.onSkyMuted, fontSize = 14.sp,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AirPage(
    data: WeatherData,
    palette: SkyPalette,
    hazeState: HazeState,
    unit: TempUnit,
) {
    val air = data.air
    PageColumn {
        item {
            RiseIn(30) {
                LargeTitle(
                    "Air Quality",
                    "What you're breathing in ${data.place.name}",
                    palette,
                )
            }
        }
        if (air != null) {
            item { RiseIn(80) { AirQualityCard(data, palette, hazeState) } }
            item {
                RiseIn(130) {
                    GlassCard(palette, hazeState, Modifier.fillMaxWidth(), contentPadding = 20.dp) {
                        Column {
                            Text(
                                "WHAT THIS MEANS FOR YOU",
                                color = palette.onSkyFaint, fontSize = 11.sp,
                                fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp,
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                when {
                                    air.usAqi <= 50 ->
                                        "The air is clean today. Outdoor exercise, open windows, " +
                                            "long walks — all good."
                                    air.usAqi <= 100 ->
                                        "Air is acceptable. Unusually sensitive people might " +
                                            "notice slight effects during long, hard exertion."
                                    air.usAqi <= 150 ->
                                        "Sensitive groups — asthma, heart or lung conditions, " +
                                            "children and older adults — should shorten outdoor " +
                                            "exertion and consider a mask in traffic."
                                    air.usAqi <= 200 ->
                                        "Everyone may start to feel effects. Wear a well-fitted " +
                                            "mask outdoors, keep windows closed, and move " +
                                            "workouts indoors."
                                    else ->
                                        "Health alert. Avoid outdoor exertion, keep windows " +
                                            "closed, run an air purifier if you have one, and " +
                                            "wear a mask if you must go out."
                                },
                                color = palette.onSky, fontSize = 15.sp, lineHeight = 22.sp,
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                "Main pollutant right now: PM2.5 at " +
                                    "${air.pm25.roundToInt()} µg/m³ — fine particles that " +
                                    "reach deep into the lungs. US AQI ${air.usAqi} is " +
                                    "${aqiLabel(air.usAqi).lowercase()}.",
                                color = palette.onSkyMuted, fontSize = 13.5.sp,
                                lineHeight = 20.sp,
                            )
                        }
                    }
                }
            }
        } else {
            item {
                RiseIn(80) {
                    GlassCard(palette, hazeState, Modifier.fillMaxWidth()) {
                        Text(
                            "Air-quality data isn't available for this location right now.",
                            color = palette.onSkyMuted, fontSize = 15.sp,
                        )
                    }
                }
            }
        }
        item {
            RiseIn(180) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DetailTile(
                        palette, hazeState, Icons.Filled.WbSunny, "UV index",
                        Modifier.weight(1f),
                    ) {
                        Text(
                            if (data.current.uvIndex.isNaN()) "--"
                            else data.current.uvIndex.roundToInt().toString(),
                            color = palette.onSky, fontSize = 34.sp,
                            fontWeight = FontWeight.W300,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            uvLabel(data.current.uvIndex),
                            color = palette.onSkyMuted, fontSize = 13.sp,
                        )
                    }
                    DetailTile(
                        palette, hazeState, Icons.Filled.Air, "Wind",
                        Modifier.weight(1f),
                    ) {
                        Text(
                            "${data.current.windSpeed.roundToInt()} km/h",
                            color = palette.onSky, fontSize = 26.sp,
                            fontWeight = FontWeight.W300,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "${windLabel(data.current.windSpeed)} from " +
                                compass(data.current.windDirection),
                            color = palette.onSkyMuted, fontSize = 13.sp,
                            lineHeight = 18.sp,
                        )
                    }
                    DetailTile(
                        palette, hazeState, Icons.Filled.Opacity, "Humidity",
                        Modifier.weight(1f),
                    ) {
                        Text(
                            "${data.current.humidity}%",
                            color = palette.onSky, fontSize = 34.sp,
                            fontWeight = FontWeight.W300,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            humidityLabel(data.current.humidity),
                            color = palette.onSkyMuted, fontSize = 13.sp,
                        )
                    }
                }
            }
        }
    }
}
