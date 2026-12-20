package com.zerocalendar.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zerocalendar.app.data.model.ThemeMode

@Immutable
data class GlassTokens(
    val isDark: Boolean,
    val canvasBackground: Color,
    val surfaceGlass: Color,
    val surfaceGlassStrong: Color,
    val borderGlass: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val divider: Color
)

val LightGlassTokens = GlassTokens(
    isDark = false,
    canvasBackground = Color(0xFFF5F6FA),
    surfaceGlass = Color(0xCCFFFFFF),
    surfaceGlassStrong = Color(0xE6FFFFFF),
    borderGlass = Color(0x80FFFFFF),
    textPrimary = Color(0xFF0E1015),
    textSecondary = Color(0xFF5A6070),
    textTertiary = Color(0xFF8C92A4),
    accent = Color(0xFF0A84FF),
    divider = Color(0x140E1015)
)

val DarkGlassTokens = GlassTokens(
    isDark = true,
    canvasBackground = Color(0xFF0A0B0F),
    surfaceGlass = Color(0xB3161820),
    surfaceGlassStrong = Color(0xD91B1E28),
    borderGlass = Color(0x26FFFFFF),
    textPrimary = Color(0xFFF5F6FA),
    textSecondary = Color(0xFF9EA4B8),
    textTertiary = Color(0xFF697084),
    accent = Color(0xFF0A84FF),
    divider = Color(0x1FFFFFFF)
)

val LocalGlassTokens = staticCompositionLocalOf { LightGlassTokens }

private val ZeroLightColorScheme = lightColorScheme(
    primary = Color(0xFF0A84FF),
    onPrimary = Color.White,
    background = Color(0xFFF5F6FA),
    onBackground = Color(0xFF0E1015),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0E1015),
    surfaceVariant = Color(0xFFECEDF3),
    onSurfaceVariant = Color(0xFF5A6070),
    outline = Color(0x220E1015),
    error = Color(0xFFFF3B30)
)

private val ZeroDarkColorScheme = darkColorScheme(
    primary = Color(0xFF0A84FF),
    onPrimary = Color.White,
    background = Color(0xFF0A0B0F),
    onBackground = Color(0xFFF5F6FA),
    surface = Color(0xFF161820),
    onSurface = Color(0xFFF5F6FA),
    surfaceVariant = Color(0xFF222531),
    onSurfaceVariant = Color(0xFF9EA4B8),
    outline = Color(0x28FFFFFF),
    error = Color(0xFFFF453A)
)

private val ZeroTypography = Typography(
    displaySmall = TextStyle(fontSize = 32.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.8).sp),
    headlineMedium = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.4).sp),
    headlineSmall = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.3).sp),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.1).sp),
    titleSmall = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.2.sp)
)

private val ZeroShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp)
)

@Composable
fun ZeroCalendarTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val tokens = if (isDark) DarkGlassTokens else LightGlassTokens
    val colors = if (isDark) ZeroDarkColorScheme else ZeroLightColorScheme

    CompositionLocalProvider(LocalGlassTokens provides tokens) {
        MaterialTheme(
            colorScheme = colors,
            typography = ZeroTypography,
            shapes = ZeroShapes,
            content = content
        )
    }
}
