package com.joy.nimbus.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.joy.nimbus.data.Condition
import com.joy.nimbus.data.ThemeMode

/**
 * The whole app is painted from one of these palettes. The sky changes with
 * the real weather and time of day; the glass cards, text and accents all
 * derive from the same palette so everything stays coherent.
 */
data class SkyPalette(
    val dark: Boolean,
    val amoled: Boolean,
    val skyTop: Color,
    val skyMid: Color,
    val skyBottom: Color,
    val glow: Color,
    val glowSecondary: Color,
    val onSky: Color,
    val onSkyMuted: Color,
    val onSkyFaint: Color,
    val glassTint: Color,
    val glassFallback: Color,
    val glassBorder: Color,
    val accent: Color,
    val chartLine: Color,
)

private fun darkPalette(
    top: Color, mid: Color, bottom: Color,
    glow: Color, glow2: Color, accent: Color,
    amoled: Boolean,
): SkyPalette = SkyPalette(
    dark = true,
    amoled = amoled,
    skyTop = if (amoled) Color.Black else top,
    skyMid = if (amoled) Color.Black else mid,
    skyBottom = if (amoled) Color.Black else bottom,
    glow = glow,
    glowSecondary = glow2,
    onSky = Color(0xFFF5F9FF),
    onSkyMuted = Color(0xFFC3D4E8),
    onSkyFaint = Color(0xFF8FA6BF),
    glassTint = Color(0xFF9DB8D6),
    glassFallback = if (amoled) Color(0xFF10151D) else Color.White.copy(alpha = 0.13f),
    glassBorder = Color.White.copy(alpha = if (amoled) 0.14f else 0.28f),
    accent = accent,
    chartLine = accent,
)

private fun lightPalette(
    top: Color, mid: Color, bottom: Color,
    glow: Color, glow2: Color, accent: Color,
): SkyPalette = SkyPalette(
    dark = false,
    amoled = false,
    skyTop = top,
    skyMid = mid,
    skyBottom = bottom,
    glow = glow,
    glowSecondary = glow2,
    onSky = Color(0xFF0E2238),
    onSkyMuted = Color(0xFF3D5A78),
    onSkyFaint = Color(0xFF6E8AA6),
    glassTint = Color.White,
    glassFallback = Color.White.copy(alpha = 0.55f),
    glassBorder = Color.White.copy(alpha = 0.75f),
    accent = accent,
    chartLine = Color(0xFFE07B24),
)

fun paletteFor(
    condition: Condition,
    isDay: Boolean,
    mode: ThemeMode,
    systemDark: Boolean,
): SkyPalette {
    val dark = when (mode) {
        ThemeMode.LIGHT -> false
        ThemeMode.AMOLED -> true
        ThemeMode.AUTO -> systemDark || !isDay
    }
    val amoled = mode == ThemeMode.AMOLED

    if (!dark) {
        return when (condition) {
            Condition.RAIN, Condition.HEAVY_RAIN, Condition.DRIZZLE, Condition.FREEZING_RAIN ->
                lightPalette(
                    Color(0xFFDCE9EF), Color(0xFFEDF3F6), Color(0xFFF7FAFB),
                    Color(0xFF9CC4D4), Color(0xFFC7DCE6), Color(0xFF2E7CA6),
                )
            Condition.THUNDERSTORM, Condition.HAIL ->
                lightPalette(
                    Color(0xFFD8DCEC), Color(0xFFECEEF6), Color(0xFFF7F7FC),
                    Color(0xFFB9AEE0), Color(0xFFD9D2F2), Color(0xFF6C5BB5),
                )
            Condition.OVERCAST, Condition.FOG ->
                lightPalette(
                    Color(0xFFE2E8EC), Color(0xFFF0F3F5), Color(0xFFFAFBFC),
                    Color(0xFFC3D0D8), Color(0xFFDDE6EB), Color(0xFF5B7A8C),
                )
            Condition.SNOW ->
                lightPalette(
                    Color(0xFFE3EEF6), Color(0xFFF2F7FB), Color(0xFFFCFEFF),
                    Color(0xFFB9D6EA), Color(0xFFDCEBF6), Color(0xFF4A90C2),
                )
            else ->
                lightPalette(
                    Color(0xFFCDE7F8), Color(0xFFEAF5FD), Color(0xFFFFFBF2),
                    Color(0xFFFFD98A), Color(0xFFBFE0F5), Color(0xFFE07B24),
                )
        }
    }

    return when {
        !isDay && (condition == Condition.CLEAR || condition == Condition.MAINLY_CLEAR) ->
            darkPalette(
                Color(0xFF040918), Color(0xFF0A1B38), Color(0xFF14305C),
                Color(0xFF7FA8E0), Color(0xFF3E6BB0), Color(0xFFFFC24D), amoled,
            )
        condition == Condition.THUNDERSTORM || condition == Condition.HAIL ->
            darkPalette(
                Color(0xFF0D1122), Color(0xFF1D2440), Color(0xFF333D66),
                Color(0xFF9D8CE8), Color(0xFF5A6BB0), Color(0xFFFFD166), amoled,
            )
        condition == Condition.RAIN || condition == Condition.HEAVY_RAIN ||
            condition == Condition.DRIZZLE || condition == Condition.FREEZING_RAIN ->
            darkPalette(
                Color(0xFF10242E), Color(0xFF1D3E4C), Color(0xFF2F5D6B),
                Color(0xFF7FC4D8), Color(0xFF3E7E96), Color(0xFF7FD4E8), amoled,
            )
        condition == Condition.SNOW ->
            darkPalette(
                Color(0xFF16283C), Color(0xFF27435E), Color(0xFF40648A),
                Color(0xFFB9D9F2), Color(0xFF6E9CC4), Color(0xFFBFE3FF), amoled,
            )
        condition == Condition.OVERCAST || condition == Condition.FOG ->
            darkPalette(
                Color(0xFF1A2530), Color(0xFF2B3B49), Color(0xFF42586B),
                Color(0xFF9FB6C4), Color(0xFF5E7A8C), Color(0xFFFFC24D), amoled,
            )
        !isDay ->
            darkPalette(
                Color(0xFF071226), Color(0xFF10264A), Color(0xFF1D4070),
                Color(0xFF8FB4E8), Color(0xFF46689E), Color(0xFFFFC24D), amoled,
            )
        condition == Condition.PARTLY_CLOUDY ->
            darkPalette(
                Color(0xFF1D5B96), Color(0xFF3E86C4), Color(0xFF8FC3E8),
                Color(0xFFFFD98A), Color(0xFFA8D4F5), Color(0xFFFFB340), amoled,
            )
        else ->
            darkPalette(
                Color(0xFF17619F), Color(0xFF2E86C8), Color(0xFF79BCE8),
                Color(0xFFFFD98A), Color(0xFFA8D4F5), Color(0xFFFFB340), amoled,
            )
    }
}

private val NimbusTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.W200,
        fontSize = 96.sp, letterSpacing = (-2).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp, letterSpacing = (-0.3).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp, letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal,
        fontSize = 16.sp, lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal,
        fontSize = 14.sp, lineHeight = 20.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp, letterSpacing = 0.4.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp, letterSpacing = 1.1.sp,
    ),
)

@Composable
fun NimbusTheme(palette: SkyPalette, content: @Composable () -> Unit) {
    val scheme = if (palette.dark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = Color(0xFF1A1206),
            background = palette.skyMid,
            onBackground = palette.onSky,
            surface = palette.skyMid,
            onSurface = palette.onSky,
            surfaceVariant = palette.glassFallback,
            onSurfaceVariant = palette.onSkyMuted,
            outline = palette.glassBorder,
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = Color.White,
            background = palette.skyMid,
            onBackground = palette.onSky,
            surface = Color.White,
            onSurface = palette.onSky,
            surfaceVariant = palette.glassFallback,
            onSurfaceVariant = palette.onSkyMuted,
            outline = palette.glassBorder,
        )
    }
    MaterialTheme(colorScheme = scheme, typography = NimbusTypography, content = content)
}
