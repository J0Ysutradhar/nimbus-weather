package com.joy.nimbus.ui

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.Umbrella
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbCloudy
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.joy.nimbus.data.Condition
import com.joy.nimbus.data.HourPoint
import com.joy.nimbus.data.TempUnit
import com.joy.nimbus.data.conditionFor
import com.joy.nimbus.data.formatTemp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// ---------------------------------------------------------------------------
// Liquid glass card — real backdrop blur on Android 12+, layered translucent
// glass with a specular edge on Android 10/11.
// ---------------------------------------------------------------------------

@Composable
fun GlassCard(
    palette: SkyPalette,
    hazeState: HazeState?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    contentPadding: Dp = 20.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    var cardModifier = modifier
        .shadow(
            elevation = if (palette.dark) 10.dp else 14.dp,
            shape = shape,
            clip = false,
            ambientColor = Color.Black.copy(alpha = 0.35f),
            spotColor = Color.Black.copy(alpha = 0.35f),
        )
        .clip(shape)

    cardModifier = if (hazeState != null && Build.VERSION.SDK_INT >= 31) {
        cardModifier.hazeEffect(hazeState) {
            blurRadius = 26.dp
            noiseFactor = 0.035f
            backgroundColor = palette.skyMid.copy(alpha = 0.25f)
            tints = listOf(
                HazeTint(
                    palette.glassTint.copy(alpha = if (palette.dark) 0.15f else 0.42f)
                )
            )
            fallbackTint = HazeTint(palette.glassFallback)
        }
    } else {
        cardModifier.background(
            Brush.verticalGradient(
                listOf(
                    palette.glassFallback.copy(
                        alpha = (palette.glassFallback.alpha + 0.10f).coerceAtMost(1f)
                    ),
                    palette.glassFallback,
                )
            )
        )
    }

    Box(
        modifier = cardModifier.border(
            width = 1.dp,
            brush = Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = if (palette.dark) 0.45f else 0.9f),
                    palette.glassBorder.copy(alpha = 0.25f),
                    Color.White.copy(alpha = if (palette.dark) 0.18f else 0.5f),
                )
            ),
            shape = shape,
        )
    ) {
        // Specular highlight along the top edge — the "liquid" sheen.
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = if (palette.dark) 0.55f else 0.95f),
                            Color.Transparent,
                        )
                    )
                )
        )
        Box(Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun SectionTitle(text: String, palette: SkyPalette, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        color = palette.onSkyFaint,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.6.sp,
        modifier = modifier.padding(start = 6.dp, bottom = 10.dp),
    )
}

/** Staggered spring entrance for each section. */
@Composable
fun RiseIn(delayMs: Int = 0, content: @Composable () -> Unit) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(delayMs.toLong())
        progress.animateTo(
            1f,
            spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessLow),
        )
    }
    Box(
        Modifier.graphicsLayer {
            alpha = progress.value.coerceIn(0f, 1f)
            translationY = (1f - progress.value) * 42f
        }
    ) { content() }
}

// ---------------------------------------------------------------------------
// Condition icon
// ---------------------------------------------------------------------------

fun conditionIcon(code: Int, isDay: Boolean): ImageVector =
    when (conditionFor(code)) {
        Condition.CLEAR, Condition.MAINLY_CLEAR ->
            if (isDay) Icons.Filled.WbSunny else Icons.Filled.NightsStay
        Condition.PARTLY_CLOUDY ->
            if (isDay) Icons.Filled.WbCloudy else Icons.Filled.NightsStay
        Condition.OVERCAST, Condition.FOG -> Icons.Filled.Cloud
        Condition.DRIZZLE -> Icons.Filled.Grain
        Condition.RAIN, Condition.FREEZING_RAIN -> Icons.Filled.Umbrella
        Condition.HEAVY_RAIN -> Icons.Filled.WaterDrop
        Condition.SNOW -> Icons.Filled.AcUnit
        Condition.THUNDERSTORM, Condition.HAIL -> Icons.Filled.Thunderstorm
    }

fun conditionIconTint(code: Int, isDay: Boolean, palette: SkyPalette): Color =
    when (conditionFor(code)) {
        Condition.CLEAR, Condition.MAINLY_CLEAR ->
            if (isDay) Color(0xFFFFB340) else Color(0xFFB9D2F2)
        Condition.PARTLY_CLOUDY -> if (isDay) Color(0xFFFFC46B) else Color(0xFFA9C2E4)
        Condition.OVERCAST, Condition.FOG ->
            if (palette.dark) Color(0xFFB9C9D8) else Color(0xFF7E97AB)
        Condition.DRIZZLE, Condition.RAIN, Condition.HEAVY_RAIN, Condition.FREEZING_RAIN ->
            Color(0xFF4FA8D8)
        Condition.SNOW -> if (palette.dark) Color(0xFFD6ECFF) else Color(0xFF7FB6DC)
        Condition.THUNDERSTORM, Condition.HAIL -> Color(0xFFFFC94D)
    }

@Composable
fun ConditionIcon(
    code: Int,
    isDay: Boolean,
    palette: SkyPalette,
    size: Dp = 28.dp,
    modifier: Modifier = Modifier,
) {
    Icon(
        imageVector = conditionIcon(code, isDay),
        contentDescription = null,
        tint = conditionIconTint(code, isDay, palette),
        modifier = modifier.size(size),
    )
}

// ---------------------------------------------------------------------------
// Animated sky — gradient, glows, and weather particles behind the glass.
// ---------------------------------------------------------------------------

private data class Particle(
    val x: Float, val y: Float, val size: Float,
    val speed: Float, val phase: Float,
)

@Composable
fun SkyBackground(
    palette: SkyPalette,
    condition: Condition,
    isDay: Boolean,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "sky")
    val time by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(60_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "skyTime",
    )
    val particles = remember(condition) {
        val random = Random(42)
        List(110) {
            Particle(
                x = random.nextFloat(),
                y = random.nextFloat(),
                size = 0.6f + random.nextFloat() * 1.8f,
                speed = 0.5f + random.nextFloat(),
                phase = random.nextFloat() * (2 * PI).toFloat(),
            )
        }
    }
    val clouds = remember {
        val random = Random(7)
        List(7) {
            Particle(
                x = random.nextFloat(),
                y = random.nextFloat() * 0.55f,
                size = 0.22f + random.nextFloat() * 0.3f,
                speed = 0.004f + random.nextFloat() * 0.008f,
                phase = random.nextFloat(),
            )
        }
    }

    Box(
        modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(palette.skyTop, palette.skyMid, palette.skyBottom)
                )
            )
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Ambient colour glows the glass picks up as you scroll.
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(palette.glow.copy(alpha = if (palette.amoled) 0.20f else 0.42f), Color.Transparent),
                    center = Offset(w * 0.82f, h * 0.10f),
                    radius = w * 0.85f,
                ),
                radius = w * 0.85f,
                center = Offset(w * 0.82f, h * 0.10f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(palette.glowSecondary.copy(alpha = if (palette.amoled) 0.14f else 0.34f), Color.Transparent),
                    center = Offset(w * 0.08f, h * 0.62f),
                    radius = w * 0.9f,
                ),
                radius = w * 0.9f,
                center = Offset(w * 0.08f, h * 0.62f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(palette.accent.copy(alpha = if (palette.amoled) 0.10f else 0.16f), Color.Transparent),
                    center = Offset(w * 0.55f, h * 1.02f),
                    radius = w * 0.95f,
                ),
                radius = w * 0.95f,
                center = Offset(w * 0.55f, h * 1.02f),
            )

            // Drifting soft cloud masses.
            val cloudAlpha = when (condition) {
                Condition.CLEAR, Condition.MAINLY_CLEAR -> 0.05f
                Condition.PARTLY_CLOUDY -> 0.10f
                else -> 0.16f
            }
            val cloudColor = if (palette.dark) Color.White else Color(0xFF9DB8CC)
            clouds.forEach { cloud ->
                val cx = ((cloud.x + time * cloud.speed * 10f) % 1.3f - 0.15f) * w
                val cy = cloud.y * h
                val r = cloud.size * w
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(cloudColor.copy(alpha = cloudAlpha), Color.Transparent),
                        center = Offset(cx, cy), radius = r,
                    ),
                    radius = r, center = Offset(cx, cy),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(cloudColor.copy(alpha = cloudAlpha * 0.8f), Color.Transparent),
                        center = Offset(cx + r * 0.55f, cy + r * 0.12f), radius = r * 0.7f,
                    ),
                    radius = r * 0.7f, center = Offset(cx + r * 0.55f, cy + r * 0.12f),
                )
            }

            when (condition) {
                Condition.RAIN, Condition.HEAVY_RAIN, Condition.DRIZZLE,
                Condition.FREEZING_RAIN, Condition.THUNDERSTORM, Condition.HAIL -> {
                    val intensity = when (condition) {
                        Condition.DRIZZLE -> 0.35f
                        Condition.HEAVY_RAIN, Condition.THUNDERSTORM, Condition.HAIL -> 1f
                        else -> 0.7f
                    }
                    val dropColor = if (palette.dark) Color(0xFFBFE2F5) else Color(0xFF5E93B8)
                    particles.forEach { p ->
                        if (p.phase / (2 * PI) > intensity) return@forEach
                        val fall = (p.y + time * p.speed * 2.4f) % 1f
                        val x = p.x * w + fall * w * 0.06f
                        val y = fall * h
                        val len = (10f + p.size * 9f) * intensity
                        drawLine(
                            color = dropColor.copy(alpha = 0.30f),
                            start = Offset(x, y),
                            end = Offset(x - len * 0.18f, y + len),
                            strokeWidth = 1.6f,
                            cap = StrokeCap.Round,
                        )
                    }
                }
                Condition.SNOW -> {
                    particles.forEach { p ->
                        val fall = (p.y + time * p.speed * 0.35f) % 1f
                        val sway = sin((time * 6f + p.phase).toDouble()).toFloat() * 14f
                        drawCircle(
                            color = Color.White.copy(alpha = 0.75f),
                            radius = p.size * 2.2f,
                            center = Offset(p.x * w + sway, fall * h),
                        )
                    }
                }
                else -> {
                    if (!isDay) {
                        // Twinkling stars.
                        particles.forEach { p ->
                            val twinkle = 0.35f + 0.65f *
                                (0.5f + 0.5f * sin((time * 40f * p.speed + p.phase).toDouble()).toFloat())
                            drawCircle(
                                color = Color.White.copy(alpha = 0.8f * twinkle),
                                radius = p.size * 1.1f,
                                center = Offset(p.x * w, p.y * h * 0.75f),
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Charts & gauges (custom-drawn, no chart library needed)
// ---------------------------------------------------------------------------

@Composable
fun HourlyTempChart(
    hours: List<HourPoint>,
    unit: TempUnit,
    palette: SkyPalette,
    columnWidth: Dp,
    modifier: Modifier = Modifier,
) {
    if (hours.size < 2) return
    val temps = hours.map { it.temperature }.map { if (it.isNaN()) 0.0 else it }
    val drawProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(1100, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        label = "chartDrawIn",
    )
    val min = temps.min()
    val max = temps.max()
    val range = (max - min).coerceAtLeast(1.0)
    Box(modifier.width(columnWidth * hours.size).height(96.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            val stepX = size.width / hours.size
            val topPad = 26f
            val bottomPad = 14f
            val chartH = size.height - topPad - bottomPad
            val points = temps.mapIndexed { i, t ->
                Offset(
                    x = stepX * i + stepX / 2,
                    y = topPad + chartH * (1f - ((t - min) / range).toFloat()),
                )
            }
            // Smooth curve through the points (Catmull-Rom -> Bezier).
            val path = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (i in 0 until points.size - 1) {
                    val p0 = points[(i - 1).coerceAtLeast(0)]
                    val p1 = points[i]
                    val p2 = points[i + 1]
                    val p3 = points[(i + 2).coerceAtMost(points.size - 1)]
                    cubicTo(
                        p1.x + (p2.x - p0.x) / 6f, p1.y + (p2.y - p0.y) / 6f,
                        p2.x - (p3.x - p1.x) / 6f, p2.y - (p3.y - p1.y) / 6f,
                        p2.x, p2.y,
                    )
                }
            }
            val fillPath = Path().apply {
                addPath(path)
                lineTo(points.last().x, size.height)
                lineTo(points.first().x, size.height)
                close()
            }
            clipRect(right = size.width * drawProgress) {
                drawPath(
                    fillPath,
                    Brush.verticalGradient(
                        listOf(palette.chartLine.copy(alpha = 0.32f), Color.Transparent)
                    ),
                )
                drawPath(
                    path,
                    color = palette.chartLine,
                    style = Stroke(width = 3.5f, cap = StrokeCap.Round),
                )
            }
            points.forEachIndexed { i, point ->
                if (i % 3 == 0 || i == points.lastIndex) {
                    drawCircle(palette.chartLine, radius = 5f, center = point)
                    drawCircle(Color.White, radius = 2.2f, center = point)
                }
            }
        }
        // Temperature labels above the curve.
        Row(Modifier.fillMaxSize()) {
            hours.forEachIndexed { i, hour ->
                Box(
                    Modifier.width(columnWidth).height(96.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    if (i % 3 == 0 || i == hours.lastIndex) {
                        Text(
                            formatTemp(hour.temperature, unit),
                            color = palette.onSky,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

fun tempColor(celsius: Double): Color = when {
    celsius <= 0 -> Color(0xFF6FB7E8)
    celsius <= 10 -> Color(0xFF4FA8D8)
    celsius <= 18 -> Color(0xFF3EC6B8)
    celsius <= 25 -> Color(0xFF7ED491)
    celsius <= 30 -> Color(0xFFFFC94D)
    celsius <= 35 -> Color(0xFFFF9644)
    else -> Color(0xFFFF5A4E)
}

@Composable
fun TempRangeBar(
    min: Double,
    max: Double,
    globalMin: Double,
    globalMax: Double,
    palette: SkyPalette,
    modifier: Modifier = Modifier,
) {
    val safeMin = if (min.isNaN()) globalMin else min
    val safeMax = if (max.isNaN()) globalMax else max
    val range = (globalMax - globalMin).takeIf { it.isFinite() && it > 0 } ?: 1.0
    val targetStart = ((safeMin - globalMin) / range).toFloat()
        .takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
    val targetEnd = ((safeMax - globalMin) / range).toFloat()
        .takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 1f
    val startFraction by animateFloatAsState(
        targetStart, tween(800, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        label = "rangeStart",
    )
    val endFraction by animateFloatAsState(
        targetEnd, tween(800, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        label = "rangeEnd",
    )
    Box(
        modifier
            .height(6.dp)
            .clip(CircleShape)
            .background(palette.onSky.copy(alpha = 0.14f))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val x1 = size.width * startFraction
            val x2 = (size.width * endFraction).coerceAtLeast(x1 + 12f)
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    listOf(tempColor(safeMin), tempColor(safeMax)),
                    startX = x1, endX = x2,
                ),
                topLeft = Offset(x1, 0f),
                size = Size(x2 - x1, size.height),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2),
            )
        }
    }
}

@Composable
fun WindCompass(directionDeg: Int, palette: SkyPalette, modifier: Modifier = Modifier) {
    Canvas(modifier.size(84.dp)) {
        val center = Offset(size.width / 2, size.height / 2)
        val radius = size.minDimension / 2 - 4f
        drawCircle(
            color = palette.onSky.copy(alpha = 0.16f),
            radius = radius, center = center,
            style = Stroke(width = 2f),
        )
        for (i in 0 until 12) {
            val angle = i * 30.0 * PI / 180.0
            val long = i % 3 == 0
            val r1 = radius - if (long) 10f else 6f
            drawLine(
                color = palette.onSky.copy(alpha = if (long) 0.55f else 0.28f),
                start = Offset(
                    center.x + (sin(angle) * r1).toFloat(),
                    center.y - (cos(angle) * r1).toFloat(),
                ),
                end = Offset(
                    center.x + (sin(angle) * radius).toFloat(),
                    center.y - (cos(angle) * radius).toFloat(),
                ),
                strokeWidth = if (long) 2.5f else 1.5f,
                cap = StrokeCap.Round,
            )
        }
        // Arrow points toward where the wind comes FROM.
        val angle = directionDeg * PI / 180.0
        val tip = Offset(
            center.x + (sin(angle) * (radius - 14f)).toFloat(),
            center.y - (cos(angle) * (radius - 14f)).toFloat(),
        )
        val tail = Offset(
            center.x - (sin(angle) * (radius - 26f)).toFloat(),
            center.y + (cos(angle) * (radius - 26f)).toFloat(),
        )
        drawLine(palette.accent, tail, tip, strokeWidth = 4f, cap = StrokeCap.Round)
        // Arrow head
        val headAngle1 = angle + PI * 0.82
        val headAngle2 = angle - PI * 0.82
        drawLine(
            palette.accent, tip,
            Offset(
                tip.x + (sin(headAngle1) * 13f).toFloat(),
                tip.y - (cos(headAngle1) * 13f).toFloat(),
            ),
            strokeWidth = 4f, cap = StrokeCap.Round,
        )
        drawLine(
            palette.accent, tip,
            Offset(
                tip.x + (sin(headAngle2) * 13f).toFloat(),
                tip.y - (cos(headAngle2) * 13f).toFloat(),
            ),
            strokeWidth = 4f, cap = StrokeCap.Round,
        )
        drawCircle(palette.accent, radius = 4f, center = center)
    }
}

@Composable
fun SunArc(
    fraction: Float,
    isDay: Boolean,
    palette: SkyPalette,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier.fillMaxWidth().height(74.dp)) {
        val w = size.width
        val h = size.height
        val horizonY = h - 10f
        val arcPath = Path().apply {
            moveTo(14f, horizonY)
            quadraticTo(w / 2, -h * 0.55f, w - 14f, horizonY)
        }
        drawPath(
            arcPath,
            color = palette.onSky.copy(alpha = 0.22f),
            style = Stroke(width = 2.5f, cap = StrokeCap.Round),
        )
        // Horizon
        drawLine(
            color = palette.onSky.copy(alpha = 0.30f),
            start = Offset(0f, horizonY),
            end = Offset(w, horizonY),
            strokeWidth = 2f,
            cap = StrokeCap.Round,
        )
        val f = fraction.coerceIn(0f, 1f)
        // Point on the quadratic bezier.
        val x0 = 14f; val y0 = horizonY
        val cx = w / 2; val cy = -h * 0.55f
        val x1 = w - 14f; val y1 = horizonY
        val mt = 1f - f
        val px = mt * mt * x0 + 2 * mt * f * cx + f * f * x1
        val py = mt * mt * y0 + 2 * mt * f * cy + f * f * y1
        val sunColor = if (isDay) Color(0xFFFFB340) else Color(0xFFB9D2F2)
        drawCircle(
            brush = Brush.radialGradient(
                listOf(sunColor.copy(alpha = 0.55f), Color.Transparent),
                center = Offset(px, py), radius = 30f,
            ),
            radius = 30f, center = Offset(px, py),
        )
        drawCircle(sunColor, radius = 8f, center = Offset(px, py))
        drawCircle(Color.White, radius = 3.5f, center = Offset(px, py))
    }
}

@Composable
fun GaugeArc(
    fraction: Float,
    color: Color,
    palette: SkyPalette,
    modifier: Modifier = Modifier,
) {
    val safeFraction = fraction.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
    val animatedFraction by animateFloatAsState(
        safeFraction,
        tween(900, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        label = "gauge",
    )
    Canvas(modifier.size(84.dp)) {
        val stroke = 9f
        val arcSize = Size(size.width - stroke, size.height - stroke)
        val topLeft = Offset(stroke / 2, stroke / 2)
        drawArc(
            color = palette.onSky.copy(alpha = 0.14f),
            startAngle = 135f, sweepAngle = 270f, useCenter = false,
            topLeft = topLeft, size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        drawArc(
            color = color,
            startAngle = 135f,
            sweepAngle = 270f * animatedFraction,
            useCenter = false,
            topLeft = topLeft, size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
    }
}

@Composable
fun DetailTile(
    palette: SkyPalette,
    hazeState: HazeState?,
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    GlassCard(palette, hazeState, modifier = modifier, cornerRadius = 24.dp, contentPadding = 16.dp) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    icon, contentDescription = null,
                    tint = palette.onSkyFaint, modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    title.uppercase(),
                    color = palette.onSkyFaint,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.3.sp,
                )
            }
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}
