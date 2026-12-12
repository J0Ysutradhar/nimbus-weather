package com.joy.nimbus.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Umbrella
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.animateFloat
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.joy.nimbus.UiState
import com.joy.nimbus.data.AlertSeverity
import com.joy.nimbus.data.Alerts
import com.joy.nimbus.data.Place
import com.joy.nimbus.data.TempUnit
import com.joy.nimbus.data.ThemeMode
import com.joy.nimbus.data.WeatherData
import com.joy.nimbus.data.aqiLabel
import com.joy.nimbus.data.compass
import com.joy.nimbus.data.formatDate
import com.joy.nimbus.data.formatDay
import com.joy.nimbus.data.formatHour
import com.joy.nimbus.data.formatTemp
import com.joy.nimbus.data.formatTime
import com.joy.nimbus.data.humidityLabel
import com.joy.nimbus.data.pressureLabel
import com.joy.nimbus.data.uvLabel
import com.joy.nimbus.data.visibilityLabel
import com.joy.nimbus.data.windLabel
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import java.time.LocalDateTime
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NimbusApp(
    state: UiState,
    palette: SkyPalette,
    themeMode: ThemeMode,
    unit: TempUnit,
    notificationsEnabled: Boolean,
    locating: Boolean,
    onThemeChange: (ThemeMode) -> Unit,
    onUnitChange: (TempUnit) -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onSearch: (String) -> Unit,
    onClearSearch: () -> Unit,
    onSelectPlace: (Place) -> Unit,
    onUseLocation: () -> Unit,
) {
    val hazeState = remember { HazeState() }
    var showSearch by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf(NimbusTab.TODAY) }
    val data = state.data

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().hazeSource(hazeState)) {
            SkyBackground(
                palette = palette,
                condition = data?.current?.condition
                    ?: com.joy.nimbus.data.Condition.PARTLY_CLOUDY,
                isDay = data?.current?.isDay ?: true,
            )
        }

        Column(Modifier.fillMaxSize()) {
            Column(
                Modifier.statusBarsPadding()
                    .padding(horizontal = 18.dp)
                    .align(Alignment.CenterHorizontally)
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
            ) {
                TopBar(
                    state = state,
                    palette = palette,
                    locating = locating,
                    onSearch = { showSearch = true },
                    onSettings = { showSettings = true },
                    onUseLocation = onUseLocation,
                )
            }

            PullToRefreshBox(
                isRefreshing = state.refreshing,
                onRefresh = onRefresh,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                if (data == null) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            start = 18.dp, end = 18.dp, top = 12.dp, bottom = 40.dp,
                        ),
                    ) {
                        item {
                            RiseIn(60) {
                                GlassCard(palette, hazeState, Modifier.fillMaxWidth()) {
                                    Column(
                                        Modifier.fillMaxWidth().padding(vertical = 36.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        if (state.loading) {
                                            CircularProgressIndicator(color = palette.accent)
                                            Spacer(Modifier.height(18.dp))
                                            Text(
                                                "Loading weather for ${state.place.name}…",
                                                color = palette.onSkyMuted, fontSize = 15.sp,
                                            )
                                        } else {
                                            Text(
                                                state.error ?: "Something went wrong.",
                                                color = palette.onSky, fontSize = 16.sp,
                                                textAlign = TextAlign.Center,
                                            )
                                            Spacer(Modifier.height(18.dp))
                                            Button(onClick = onRefresh) {
                                                Icon(Icons.Filled.Refresh, null, Modifier.size(18.dp))
                                                Spacer(Modifier.width(8.dp))
                                                Text("Try again")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    androidx.compose.animation.AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = {
                            val direction =
                                if (targetState.ordinal > initialState.ordinal) 1 else -1
                            (androidx.compose.animation.slideInHorizontally(
                                animationSpec = androidx.compose.animation.core.spring(
                                    dampingRatio = 0.86f,
                                    stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow,
                                ),
                            ) { fullWidth -> direction * fullWidth / 4 } +
                                androidx.compose.animation.fadeIn(
                                    androidx.compose.animation.core.tween(260)
                                ) +
                                androidx.compose.animation.scaleIn(
                                    initialScale = 0.985f,
                                    animationSpec = androidx.compose.animation.core.tween(320),
                                )) togetherWith
                                (androidx.compose.animation.slideOutHorizontally(
                                    animationSpec = androidx.compose.animation.core.tween(240),
                                ) { fullWidth -> -direction * fullWidth / 5 } +
                                    androidx.compose.animation.fadeOut(
                                        androidx.compose.animation.core.tween(180)
                                    ))
                        },
                        label = "tabContent",
                    ) { tab ->
                        when (tab) {
                            NimbusTab.TODAY -> TodayPage(data, state, palette, hazeState, unit)
                            NimbusTab.HOURLY -> HourlyPage(data, palette, hazeState, unit)
                            NimbusTab.DAYS -> DaysPage(data, palette, hazeState, unit)
                            NimbusTab.AIR -> AirPage(data, palette, hazeState, unit)
                        }
                    }
                }
            }
        }

        if (data != null) {
            FloatingTabBar(
                selected = selectedTab,
                palette = palette,
                hazeState = hazeState,
                isDay = data.current.isDay,
                onSelect = { selectedTab = it },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }

    if (showSearch) {
        SearchSheet(
            state = state,
            palette = palette,
            onDismiss = { showSearch = false; onClearSearch() },
            onSearch = onSearch,
            onSelect = { place ->
                showSearch = false
                onClearSearch()
                onSelectPlace(place)
            },
            onUseLocation = {
                showSearch = false
                onUseLocation()
            },
        )
    }

    if (showSettings) {
        SettingsSheet(
            palette = palette,
            themeMode = themeMode,
            unit = unit,
            notificationsEnabled = notificationsEnabled,
            onDismiss = { showSettings = false },
            onThemeChange = onThemeChange,
            onUnitChange = onUnitChange,
            onNotificationsChange = onNotificationsChange,
        )
    }
}

// ---------------------------------------------------------------------------
// Top bar
// ---------------------------------------------------------------------------

@Composable
fun TopBar(
    state: UiState,
    palette: SkyPalette,
    locating: Boolean,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    onUseLocation: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.LocationOn, null,
                    tint = palette.accent, modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    state.place.name,
                    color = palette.onSky,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp,
                )
            }
            if (state.place.subtitle.isNotBlank()) {
                Text(
                    state.place.subtitle,
                    color = palette.onSkyMuted, fontSize = 13.sp,
                    modifier = Modifier.padding(start = 24.dp),
                )
            }
        }
        GlassIconButton(palette, Icons.Filled.MyLocation, "Use my location", locating, onUseLocation)
        Spacer(Modifier.width(9.dp))
        GlassIconButton(palette, Icons.Filled.Search, "Search city", false, onSearch)
        Spacer(Modifier.width(9.dp))
        GlassIconButton(palette, Icons.Filled.Tune, "Settings", false, onSettings)
    }
}

@Composable
fun GlassIconButton(
    palette: SkyPalette,
    icon: ImageVector,
    description: String,
    busy: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember {
        androidx.compose.foundation.interaction.MutableInteractionSource()
    }
    val pressed by interaction.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = 0.55f,
            stiffness = androidx.compose.animation.core.Spring.StiffnessMedium,
        ),
        label = "iconButtonScale",
    )
    Box(
        Modifier
            .size(44.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .background(palette.glassFallback)
            .border(1.dp, palette.glassBorder, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (busy) {
            CircularProgressIndicator(
                color = palette.accent,
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.5.dp,
            )
        } else {
            IconButton(onClick = onClick, interactionSource = interaction) {
                Icon(icon, description, tint = palette.onSky, modifier = Modifier.size(21.dp))
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Hero
// ---------------------------------------------------------------------------

@Composable
fun HeroCard(
    data: WeatherData,
    palette: SkyPalette,
    hazeState: HazeState,
    unit: TempUnit,
) {
    val cur = data.current
    val animatedTemp = remember { Animatable(cur.temperature.toFloat()) }
    LaunchedEffect(cur.temperature) {
        animatedTemp.animateTo(
            cur.temperature.toFloat(),
            spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessLow),
        )
    }

    GlassCard(palette, hazeState, Modifier.fillMaxWidth(), cornerRadius = 32.dp, contentPadding = 24.dp) {
        Column {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(
                        formatDate(cur.time.toLocalDate()),
                        color = palette.onSkyMuted, fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        formatTemp(animatedTemp.value.toDouble(), unit, withUnit = true),
                        color = palette.onSky,
                        fontSize = 84.sp,
                        fontWeight = FontWeight.W200,
                        letterSpacing = (-2).sp,
                        lineHeight = 88.sp,
                    )
                    Text(
                        cur.label,
                        color = palette.onSky, fontSize = 21.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        buildString {
                            append("Feels like ${formatTemp(cur.feelsLike, unit)}")
                            data.today?.let {
                                append("  ·  H ${formatTemp(it.tempMax, unit)}  L ${formatTemp(it.tempMin, unit)}")
                            }
                        },
                        color = palette.onSkyMuted, fontSize = 14.sp,
                    )
                }
                val floatTransition = androidx.compose.animation.core.rememberInfiniteTransition(
                    label = "heroFloat"
                )
                val floatOffset by floatTransition.animateFloat(
                    initialValue = -6f,
                    targetValue = 6f,
                    animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                        animation = androidx.compose.animation.core.tween(
                            2600,
                            easing = androidx.compose.animation.core.FastOutSlowInEasing,
                        ),
                        repeatMode = androidx.compose.animation.core.RepeatMode.Reverse,
                    ),
                    label = "heroFloatOffset",
                )
                Box(
                    Modifier.graphicsLayer { translationY = floatOffset },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier.size(118.dp).clip(CircleShape).background(
                            Brush.radialGradient(
                                listOf(
                                    conditionIconTint(cur.weatherCode, cur.isDay, palette)
                                        .copy(alpha = 0.32f),
                                    Color.Transparent,
                                )
                            )
                        )
                    )
                    ConditionIcon(cur.weatherCode, cur.isDay, palette, size = 84.dp)
                }
            }

            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeroChip(palette, Icons.Filled.Opacity, "${cur.humidity}% humidity")
                HeroChip(
                    palette, Icons.Filled.Air,
                    "${cur.windSpeed.roundToInt()} km/h ${compass(cur.windDirection)}",
                )
                data.air?.let { air ->
                    HeroChip(palette, Icons.Filled.Cloud, "AQI ${air.usAqi}", aqiColor(air.usAqi))
                }
            }
        }
    }
}

@Composable
fun HeroChip(
    palette: SkyPalette,
    icon: ImageVector,
    text: String,
    iconTint: Color? = null,
) {
    Row(
        Modifier
            .clip(CircleShape)
            .background(palette.onSky.copy(alpha = 0.10f))
            .border(1.dp, palette.glassBorder.copy(alpha = 0.6f), CircleShape)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = iconTint ?: palette.accent, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, color = palette.onSky, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

// ---------------------------------------------------------------------------
// Alert banner
// ---------------------------------------------------------------------------

@Composable
fun AlertBanner(
    alert: com.joy.nimbus.data.WeatherAlert,
    palette: SkyPalette,
    hazeState: HazeState,
) {
    val color = when (alert.severity) {
        AlertSeverity.SEVERE -> Color(0xFFFF6B5E)
        AlertSeverity.WARNING -> Color(0xFFFFB340)
        AlertSeverity.INFO -> Color(0xFF5EB1E8)
    }
    GlassCard(palette, hazeState, Modifier.fillMaxWidth(), cornerRadius = 24.dp, contentPadding = 16.dp) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                Modifier.size(40.dp).clip(CircleShape)
                    .background(color.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (alert.severity == AlertSeverity.INFO) Icons.Filled.Info
                    else Icons.Filled.Warning,
                    null, tint = color, modifier = Modifier.size(21.dp),
                )
            }
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    alert.title, color = palette.onSky,
                    fontSize = 15.sp, fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(3.dp))
                Text(alert.body, color = palette.onSkyMuted, fontSize = 13.5.sp, lineHeight = 19.sp)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Hourly
// ---------------------------------------------------------------------------

@Composable
fun HourlyCard(
    data: WeatherData,
    palette: SkyPalette,
    hazeState: HazeState,
    unit: TempUnit,
) {
    val hours = data.next24Hours
    val columnWidth = 58.dp
    Column {
        SectionTitle("Hourly forecast", palette)
        GlassCard(palette, hazeState, Modifier.fillMaxWidth(), contentPadding = 18.dp) {
            Column(Modifier.horizontalScroll(rememberScrollState())) {
                Row {
                    hours.forEachIndexed { index, hour ->
                        Column(
                            Modifier.width(columnWidth),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                if (index == 0) "Now" else formatHour(hour.time),
                                color = if (index == 0) palette.accent else palette.onSkyMuted,
                                fontSize = 12.5.sp,
                                fontWeight = if (index == 0) FontWeight.Bold else FontWeight.Medium,
                            )
                            Spacer(Modifier.height(9.dp))
                            ConditionIcon(hour.weatherCode, hour.isDay, palette, size = 25.dp)
                            Spacer(Modifier.height(7.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Filled.WaterDrop, null,
                                    tint = Color(0xFF4FA8D8),
                                    modifier = Modifier.size(11.dp),
                                )
                                Text(
                                    "${hour.precipProbability}%",
                                    color = if (hour.precipProbability >= 40)
                                        Color(0xFF4FA8D8) else palette.onSkyFaint,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                HourlyTempChart(hours, unit, palette, columnWidth)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Daily
// ---------------------------------------------------------------------------

@Composable
fun DailyCard(
    data: WeatherData,
    palette: SkyPalette,
    hazeState: HazeState,
    unit: TempUnit,
    initiallyExpanded: Boolean = false,
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    var expandedDay by remember { mutableStateOf<Int?>(null) }
    val globalMin = data.daily.minOf { it.tempMin }
    val globalMax = data.daily.maxOf { it.tempMax }
    Column {
        SectionTitle("${data.daily.size}-day forecast", palette)
        GlassCard(palette, hazeState, Modifier.fillMaxWidth(), contentPadding = 18.dp) {
            Column {
                val visible = if (expanded) data.daily else data.daily.take(7)
                visible.forEachIndexed { index, day ->
                    Row(
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                expandedDay = if (expandedDay == index) null else index
                            }
                            .padding(vertical = 7.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            if (index == 0) "Today" else formatDay(day.date),
                            color = palette.onSky,
                            fontSize = 14.5.sp,
                            fontWeight = if (index == 0) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.width(52.dp),
                        )
                        ConditionIcon(day.weatherCode, true, palette, size = 23.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (day.precipProbabilityMax >= 20) "${day.precipProbabilityMax}%" else "",
                            color = Color(0xFF4FA8D8), fontSize = 11.5.sp,
                            modifier = Modifier.width(36.dp),
                        )
                        Text(
                            formatTemp(day.tempMin, unit),
                            color = palette.onSkyMuted, fontSize = 14.5.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(38.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        TempRangeBar(
                            day.tempMin, day.tempMax, globalMin, globalMax, palette,
                            Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            formatTemp(day.tempMax, unit),
                            color = palette.onSky, fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.width(38.dp),
                        )
                    }
                    AnimatedVisibility(
                        visible = expandedDay == index,
                        enter = fadeIn() + expandVertically(
                            androidx.compose.animation.core.spring(
                                dampingRatio = 0.85f,
                                stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow,
                            )
                        ),
                        exit = fadeOut() + shrinkVertically(),
                    ) {
                        Column(
                            Modifier.fillMaxWidth()
                                .padding(start = 56.dp, end = 8.dp, top = 2.dp, bottom = 10.dp)
                        ) {
                            Text(
                                day.label,
                                color = palette.onSky, fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                buildString {
                                    day.sunrise?.let { append("Sunrise ${formatTime(it)}") }
                                    day.sunset?.let { append("  ·  Sunset ${formatTime(it)}") }
                                    append("\nUV max ${if (day.uvMax.isNaN()) "--" else day.uvMax.roundToInt()} (${uvLabel(day.uvMax)})")
                                    append("  ·  Rain ${String.format("%.1f", day.precipSum)} mm (${day.precipProbabilityMax}%)")
                                    append("\nWind up to ${day.windMax.roundToInt()} km/h, gusts ${day.gustMax.roundToInt()} km/h from ${compass(day.windDirection)}")
                                    append("\nFeels like ${formatTemp(day.feelsMin, unit)} to ${formatTemp(day.feelsMax, unit)}")
                                },
                                color = palette.onSkyMuted, fontSize = 13.sp,
                                lineHeight = 19.sp,
                            )
                        }
                    }
                    if (index < visible.lastIndex) {
                        HorizontalDivider(color = palette.onSky.copy(alpha = 0.08f))
                    }
                }
                if (data.daily.size > 7 && !initiallyExpanded) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (expanded) "Show less" else "Show all ${data.daily.size} days",
                        color = palette.accent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { expanded = !expanded }
                            .padding(vertical = 8.dp),
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Details grid
// ---------------------------------------------------------------------------

@Composable
fun DetailsSection(
    data: WeatherData,
    palette: SkyPalette,
    hazeState: HazeState,
    unit: TempUnit,
) {
    val cur = data.current
    val today = data.today
    Column {
        SectionTitle("Conditions", palette)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DetailTile(
                    palette, hazeState, Icons.Filled.Thermostat, "Feels like",
                    Modifier.weight(1f),
                ) {
                    Text(
                        formatTemp(cur.feelsLike, unit),
                        color = palette.onSky, fontSize = 34.sp, fontWeight = FontWeight.W300,
                    )
                    Spacer(Modifier.height(6.dp))
                    val diff = cur.feelsLike - cur.temperature
                    Text(
                        when {
                            abs(diff) < 1 -> "Similar to the actual temperature."
                            diff > 0 -> "Humidity is making it feel warmer."
                            else -> "Wind is making it feel cooler."
                        },
                        color = palette.onSkyMuted, fontSize = 13.sp, lineHeight = 18.sp,
                    )
                }
                DetailTile(
                    palette, hazeState, Icons.Filled.WbSunny, "UV index",
                    Modifier.weight(1f),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        GaugeArc(
                            fraction = (cur.uvIndex / 11.0).toFloat(),
                            color = uvColor(cur.uvIndex),
                            palette = palette,
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                if (cur.uvIndex.isNaN()) "--" else cur.uvIndex.roundToInt().toString(),
                                color = palette.onSky, fontSize = 26.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(uvLabel(cur.uvIndex), color = palette.onSkyMuted, fontSize = 12.sp)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Peak today ${today?.uvMax?.roundToInt() ?: "--"} · ${uvLabel(today?.uvMax ?: Double.NaN)}",
                        color = palette.onSkyMuted, fontSize = 13.sp,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DetailTile(
                    palette, hazeState, Icons.Filled.Air, "Wind",
                    Modifier.weight(1f),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        WindCompass(cur.windDirection, palette)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                "${cur.windSpeed.roundToInt()}",
                                color = palette.onSky, fontSize = 30.sp,
                                fontWeight = FontWeight.W300,
                            )
                            Text("km/h", color = palette.onSkyMuted, fontSize = 12.sp)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "${windLabel(cur.windSpeed)} from ${compass(cur.windDirection)} · " +
                            "gusts ${cur.windGusts.roundToInt()} km/h",
                        color = palette.onSkyMuted, fontSize = 13.sp, lineHeight = 18.sp,
                    )
                }
                DetailTile(
                    palette, hazeState, Icons.Filled.Opacity, "Humidity",
                    Modifier.weight(1f),
                ) {
                    Text(
                        "${cur.humidity}%",
                        color = palette.onSky, fontSize = 34.sp, fontWeight = FontWeight.W300,
                    )
                    Spacer(Modifier.height(10.dp))
                    ProgressBar(cur.humidity / 100f, Color(0xFF4FA8D8), palette)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "${humidityLabel(cur.humidity)} · dew point ${formatTemp(cur.dewPoint, unit)}",
                        color = palette.onSkyMuted, fontSize = 13.sp, lineHeight = 18.sp,
                    )
                }
            }

            // Sunrise / sunset full width
            if (today?.sunrise != null && today.sunset != null) {
                DetailTile(
                    palette, hazeState, Icons.Filled.WbTwilight, "Sunrise & sunset",
                    Modifier.fillMaxWidth(),
                ) {
                    val now = cur.time
                    val fraction = sunFraction(today.sunrise, today.sunset, now)
                    SunArc(fraction, cur.isDay, palette)
                    Row(Modifier.fillMaxWidth()) {
                        Column(Modifier.weight(1f)) {
                            Text("Sunrise", color = palette.onSkyFaint, fontSize = 12.sp)
                            Text(
                                formatTime(today.sunrise), color = palette.onSky,
                                fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Sunset", color = palette.onSkyFaint, fontSize = 12.sp)
                            Text(
                                formatTime(today.sunset), color = palette.onSky,
                                fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DetailTile(
                    palette, hazeState, Icons.Filled.Compress, "Pressure",
                    Modifier.weight(1f),
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            if (cur.pressure.isNaN()) "--" else cur.pressure.roundToInt().toString(),
                            color = palette.onSky, fontSize = 34.sp, fontWeight = FontWeight.W300,
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "hPa", color = palette.onSkyMuted, fontSize = 13.sp,
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        pressureLabel(cur.pressure),
                        color = palette.onSkyMuted, fontSize = 13.sp, lineHeight = 18.sp,
                    )
                }
                DetailTile(
                    palette, hazeState, Icons.Filled.Visibility, "Visibility",
                    Modifier.weight(1f),
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            if (cur.visibilityKm.isNaN()) "--"
                            else if (cur.visibilityKm >= 10) cur.visibilityKm.roundToInt().toString()
                            else String.format("%.1f", cur.visibilityKm),
                            color = palette.onSky, fontSize = 34.sp, fontWeight = FontWeight.W300,
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "km", color = palette.onSkyMuted, fontSize = 13.sp,
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        visibilityLabel(cur.visibilityKm),
                        color = palette.onSkyMuted, fontSize = 13.sp, lineHeight = 18.sp,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DetailTile(
                    palette, hazeState, Icons.Filled.Cloud, "Cloud cover",
                    Modifier.weight(1f),
                ) {
                    Text(
                        "${cur.cloudCover}%",
                        color = palette.onSky, fontSize = 34.sp, fontWeight = FontWeight.W300,
                    )
                    Spacer(Modifier.height(10.dp))
                    ProgressBar(cur.cloudCover / 100f, palette.onSkyMuted, palette)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        when {
                            cur.cloudCover < 15 -> "Mostly clear skies."
                            cur.cloudCover < 50 -> "Scattered clouds."
                            cur.cloudCover < 85 -> "Mostly cloudy."
                            else -> "Fully overcast."
                        },
                        color = palette.onSkyMuted, fontSize = 13.sp, lineHeight = 18.sp,
                    )
                }
                DetailTile(
                    palette, hazeState, Icons.Filled.Umbrella, "Precipitation",
                    Modifier.weight(1f),
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            String.format("%.1f", today?.precipSum ?: cur.precipitation),
                            color = palette.onSky, fontSize = 34.sp, fontWeight = FontWeight.W300,
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "mm today", color = palette.onSkyMuted, fontSize = 13.sp,
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "${today?.precipProbabilityMax ?: 0}% chance of rain today.",
                        color = palette.onSkyMuted, fontSize = 13.sp, lineHeight = 18.sp,
                    )
                }
            }
        }
    }
}

@Composable
fun ProgressBar(fraction: Float, color: Color, palette: SkyPalette) {
    Box(
        Modifier.fillMaxWidth().height(7.dp).clip(CircleShape)
            .background(palette.onSky.copy(alpha = 0.14f))
    ) {
        Box(
            Modifier.fillMaxWidth(fraction.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f).height(7.dp)
                .clip(CircleShape).background(color)
        )
    }
}

private fun sunFraction(sunrise: LocalDateTime, sunset: LocalDateTime, now: LocalDateTime): Float {
    val total = java.time.Duration.between(sunrise, sunset).toMinutes().toFloat()
    if (total <= 0) return 0.5f
    val elapsed = java.time.Duration.between(sunrise, now).toMinutes().toFloat()
    return (elapsed / total).coerceIn(0f, 1f)
}

private fun uvColor(uv: Double): Color = when {
    uv.isNaN() -> Color.Gray
    uv < 3 -> Color(0xFF3EC65E)
    uv < 6 -> Color(0xFFFFC94D)
    uv < 8 -> Color(0xFFFF9644)
    uv < 11 -> Color(0xFFFF5A4E)
    else -> Color(0xFFB45EE8)
}

// ---------------------------------------------------------------------------
// Air quality
// ---------------------------------------------------------------------------

fun aqiColor(aqi: Int): Color = when {
    aqi <= 50 -> Color(0xFF3EC65E)
    aqi <= 100 -> Color(0xFFFFC94D)
    aqi <= 150 -> Color(0xFFFF9644)
    aqi <= 200 -> Color(0xFFFF5A4E)
    aqi <= 300 -> Color(0xFFB45EE8)
    else -> Color(0xFF9E2B4E)
}

@Composable
fun AirQualityCard(data: WeatherData, palette: SkyPalette, hazeState: HazeState) {
    val air = data.air ?: return
    Column {
        SectionTitle("Air quality", palette)
        GlassCard(palette, hazeState, Modifier.fillMaxWidth(), contentPadding = 20.dp) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        air.usAqi.toString(),
                        color = aqiColor(air.usAqi),
                        fontSize = 52.sp, fontWeight = FontWeight.W300,
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "US AQI · ${aqiLabel(air.usAqi)}",
                            color = palette.onSky, fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            when {
                                air.usAqi <= 50 -> "Air is clean. Enjoy being outdoors."
                                air.usAqi <= 100 -> "Acceptable for most people."
                                air.usAqi <= 150 -> "Sensitive people should limit long outdoor exertion."
                                air.usAqi <= 200 -> "Everyone may feel effects. Consider a mask outdoors."
                                else -> "Health alert — avoid outdoor exertion, keep windows closed."
                            },
                            color = palette.onSkyMuted, fontSize = 13.sp, lineHeight = 18.sp,
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                // AQI scale with marker
                Box(Modifier.fillMaxWidth()) {
                    Box(
                        Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xFF3EC65E), Color(0xFFFFC94D), Color(0xFFFF9644),
                                    Color(0xFFFF5A4E), Color(0xFFB45EE8), Color(0xFF9E2B4E),
                                )
                            )
                        )
                    )
                    val markerFraction = (air.usAqi / 400f).coerceIn(0.01f, 0.99f)
                    Box(
                        Modifier.fillMaxWidth(markerFraction).height(8.dp),
                        contentAlignment = Alignment.CenterEnd,
                    ) {
                        Box(
                            Modifier.size(16.dp).clip(CircleShape)
                                .background(Color.White)
                                .border(3.dp, aqiColor(air.usAqi), CircleShape)
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
                val pollutants = listOf(
                    "PM2.5" to air.pm25,
                    "PM10" to air.pm10,
                    "Ozone" to air.ozone,
                    "NO₂" to air.nitrogenDioxide,
                    "CO" to air.carbonMonoxide,
                    "SO₂" to air.sulphurDioxide,
                )
                pollutants.chunked(3).forEach { rowItems ->
                    Row(Modifier.fillMaxWidth()) {
                        rowItems.forEach { (name, value) ->
                            Column(Modifier.weight(1f)) {
                                Text(name, color = palette.onSkyFaint, fontSize = 12.sp)
                                Text(
                                    if (value.isNaN()) "--" else value.roundToInt().toString(),
                                    color = palette.onSky, fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text("µg/m³", color = palette.onSkyFaint, fontSize = 11.sp)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Search sheet
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SearchSheet(
    state: UiState,
    palette: SkyPalette,
    onDismiss: () -> Unit,
    onSearch: (String) -> Unit,
    onSelect: (Place) -> Unit,
    onUseLocation: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (palette.dark) Color(0xFF111A29) else Color(0xFFF7FAFC),
        contentColor = palette.onSky,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp)
                .navigationBarsPadding().padding(bottom = 24.dp)
        ) {
            Text(
                "Search city", color = palette.onSky,
                fontSize = 20.sp, fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it; onSearch(it) },
                placeholder = { Text("e.g. Chattogram, London, Tokyo…") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                trailingIcon = {
                    if (state.searching) {
                        CircularProgressIndicator(
                            Modifier.size(20.dp), color = palette.accent, strokeWidth = 2.5.dp,
                        )
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.onSky.copy(alpha = 0.25f),
                    focusedTextColor = palette.onSky,
                    unfocusedTextColor = palette.onSky,
                    cursorColor = palette.accent,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(14.dp))

            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .clickable { onUseLocation() }.padding(vertical = 12.dp, horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.MyLocation, null, tint = palette.accent)
                Spacer(Modifier.width(12.dp))
                Text(
                    "Use my current location",
                    color = palette.onSky, fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            AnimatedVisibility(
                visible = state.searchResults.isNotEmpty(),
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Column {
                    HorizontalDivider(color = palette.onSky.copy(alpha = 0.10f))
                    state.searchResults.take(8).forEach { place ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                .clickable { onSelect(place) }
                                .padding(vertical = 12.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Filled.LocationOn, null,
                                tint = palette.onSkyFaint, modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    place.name, color = palette.onSky,
                                    fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold,
                                )
                                if (place.subtitle.isNotBlank()) {
                                    Text(
                                        place.subtitle, color = palette.onSkyMuted,
                                        fontSize = 13.sp,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (query.length < 2) {
                Spacer(Modifier.height(10.dp))
                Text(
                    "POPULAR", color = palette.onSkyFaint, fontSize = 11.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp,
                )
                Spacer(Modifier.height(10.dp))
                val popular = listOf(
                    Place("Dhaka", "Dhaka Division", "Bangladesh", 23.8103, 90.4125),
                    Place("Chattogram", "Chattogram Division", "Bangladesh", 22.3569, 91.7832),
                    Place("Khulna", "Khulna Division", "Bangladesh", 22.8456, 89.5403),
                    Place("Rajshahi", "Rajshahi Division", "Bangladesh", 24.3745, 88.6042),
                    Place("Sylhet", "Sylhet Division", "Bangladesh", 24.9045, 91.8611),
                    Place("Cox's Bazar", "Chattogram Division", "Bangladesh", 21.4272, 92.0058),
                    Place("Barishal", "Barishal Division", "Bangladesh", 22.7010, 90.3535),
                    Place("Rangpur", "Rangpur Division", "Bangladesh", 25.7439, 89.2752),
                    Place("Kolkata", "West Bengal", "India", 22.5726, 88.3639),
                    Place("Dubai", "Dubai", "United Arab Emirates", 25.2048, 55.2708),
                    Place("London", "England", "United Kingdom", 51.5074, -0.1278),
                    Place("New York", "New York", "United States", 40.7128, -74.0060),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    popular.forEach { place ->
                        Text(
                            place.name,
                            color = palette.onSky, fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.clip(CircleShape)
                                .background(palette.onSky.copy(alpha = 0.08f))
                                .border(1.dp, palette.onSky.copy(alpha = 0.14f), CircleShape)
                                .clickable { onSelect(place) }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Settings sheet
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    palette: SkyPalette,
    themeMode: ThemeMode,
    unit: TempUnit,
    notificationsEnabled: Boolean,
    onDismiss: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onUnitChange: (TempUnit) -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (palette.dark) Color(0xFF111A29) else Color(0xFFF7FAFC),
        contentColor = palette.onSky,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp)
                .navigationBarsPadding().padding(bottom = 28.dp)
        ) {
            Text(
                "Settings", color = palette.onSky,
                fontSize = 20.sp, fontWeight = FontWeight.Bold,
            )

            Spacer(Modifier.height(20.dp))
            Text(
                "APPEARANCE", color = palette.onSkyFaint, fontSize = 11.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp,
            )
            Spacer(Modifier.height(10.dp))
            val themes = listOf(
                ThemeMode.AUTO to "Auto",
                ThemeMode.LIGHT to "White",
                ThemeMode.AMOLED to "AMOLED",
            )
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                themes.forEachIndexed { index, (mode, label) ->
                    SegmentedButton(
                        selected = themeMode == mode,
                        onClick = { onThemeChange(mode) },
                        shape = SegmentedButtonDefaults.itemShape(index, themes.size),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = palette.accent,
                            activeContentColor = Color(0xFF1A1206),
                            inactiveContainerColor = Color.Transparent,
                            inactiveContentColor = palette.onSky,
                        ),
                        icon = {
                            Icon(
                                when (mode) {
                                    ThemeMode.AUTO -> Icons.Filled.WbTwilight
                                    ThemeMode.LIGHT -> Icons.Filled.LightMode
                                    ThemeMode.AMOLED -> Icons.Filled.DarkMode
                                },
                                null, Modifier.size(17.dp),
                            )
                        },
                    ) { Text(label, fontWeight = FontWeight.SemiBold) }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Auto follows the sky — bright by day, deep at night. " +
                    "AMOLED is pure black for OLED screens.",
                color = palette.onSkyMuted, fontSize = 13.sp, lineHeight = 18.sp,
            )

            Spacer(Modifier.height(22.dp))
            Text(
                "TEMPERATURE", color = palette.onSkyFaint, fontSize = 11.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp,
            )
            Spacer(Modifier.height(10.dp))
            val units = listOf(TempUnit.CELSIUS to "°C Celsius", TempUnit.FAHRENHEIT to "°F Fahrenheit")
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                units.forEachIndexed { index, (u, label) ->
                    SegmentedButton(
                        selected = unit == u,
                        onClick = { onUnitChange(u) },
                        shape = SegmentedButtonDefaults.itemShape(index, units.size),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = palette.accent,
                            activeContentColor = Color(0xFF1A1206),
                            inactiveContainerColor = Color.Transparent,
                            inactiveContentColor = palette.onSky,
                        ),
                    ) { Text(label, fontWeight = FontWeight.SemiBold) }
                }
            }

            Spacer(Modifier.height(22.dp))
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(42.dp).clip(CircleShape)
                        .background(palette.accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Notifications, null, tint = palette.accent)
                }
                Spacer(Modifier.width(13.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Significant weather alerts",
                        color = palette.onSky, fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "Storms, heavy rain, extreme heat, unhealthy air — " +
                            "only when it really matters.",
                        color = palette.onSkyMuted, fontSize = 13.sp, lineHeight = 18.sp,
                    )
                }
                Switch(
                    checked = notificationsEnabled,
                    onCheckedChange = onNotificationsChange,
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = palette.accent,
                        checkedThumbColor = Color.White,
                    ),
                )
            }

            Spacer(Modifier.height(24.dp))
            HorizontalDivider(color = palette.onSky.copy(alpha = 0.10f))
            Spacer(Modifier.height(14.dp))
            Text(
                "Nimbus Weather 1.2 · Data by Open-Meteo (free & open). " +
                    "No account, no ads, no tracking — your location is only used " +
                    "to fetch your local forecast.",
                color = palette.onSkyFaint, fontSize = 12.5.sp, lineHeight = 18.sp,
            )
        }
    }
}

@Composable
fun rememberPalette(state: UiState, themeMode: ThemeMode): SkyPalette {
    val systemDark = isSystemInDarkTheme()
    val condition = state.data?.current?.condition
        ?: com.joy.nimbus.data.Condition.PARTLY_CLOUDY
    val isDay = state.data?.current?.isDay ?: true
    return paletteFor(condition, isDay, themeMode, systemDark)
}
