package com.hachihi.remote.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp
import com.hachihi.remote.data.ThemeMode
import java.util.Calendar

private val DayScheme: ColorScheme = lightColorScheme(
    primary = DayPrimary,
    onPrimary = DayOnPrimary,
    primaryContainer = DayPrimaryContainer,
    onPrimaryContainer = DayOnPrimaryContainer,
    secondary = DaySecondary,
    background = DayBackground,
    onBackground = DayOnSurface,
    surface = DaySurface,
    onSurface = DayOnSurface,
    surfaceVariant = DaySurfaceVariant,
    onSurfaceVariant = DayOnSurfaceVariant,
    outline = DayOutline,
    outlineVariant = DayOutline
)

private val NightScheme: ColorScheme = darkColorScheme(
    primary = NightPrimary,
    onPrimary = NightOnPrimary,
    primaryContainer = NightPrimaryContainer,
    onPrimaryContainer = NightOnPrimaryContainer,
    secondary = NightSecondary,
    background = NightBackground,
    onBackground = NightOnSurface,
    surface = NightSurface,
    onSurface = NightOnSurface,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = NightOnSurfaceVariant,
    outline = NightOutline,
    outlineVariant = NightOutline
)

private val DawnScheme: ColorScheme = lightColorScheme(
    primary = DawnPrimary,
    onPrimary = DawnOnPrimary,
    primaryContainer = DawnPrimaryContainer,
    onPrimaryContainer = DawnOnPrimaryContainer,
    secondary = DawnPrimary,
    background = DawnBackground,
    onBackground = DawnOnSurface,
    surface = DawnSurface,
    onSurface = DawnOnSurface,
    surfaceVariant = DawnSurfaceVariant,
    onSurfaceVariant = DawnOnSurfaceVariant,
    outline = DawnOutline,
    outlineVariant = DawnOutline
)

private val DuskScheme: ColorScheme = lightColorScheme(
    primary = DuskPrimary,
    onPrimary = DuskOnPrimary,
    primaryContainer = DuskPrimaryContainer,
    onPrimaryContainer = DuskOnPrimaryContainer,
    secondary = DuskPrimary,
    background = DuskBackground,
    onBackground = DuskOnSurface,
    surface = DuskSurface,
    onSurface = DuskOnSurface,
    surfaceVariant = DuskSurfaceVariant,
    onSurfaceVariant = DuskOnSurfaceVariant,
    outline = DuskOutline,
    outlineVariant = DuskOutline
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

val LocalIsDarkTheme = staticCompositionLocalOf { false }

fun resolveEffectiveTheme(mode: ThemeMode): ThemeMode {
    if (mode != ThemeMode.AUTO) return mode
    val cal = Calendar.getInstance()
    val minutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    return when {
        minutes < 330 || minutes >= 1110 -> ThemeMode.NIGHT
        minutes < 480 -> ThemeMode.DAWN
        minutes < 1050 -> ThemeMode.DAY
        else -> ThemeMode.DUSK
    }
}

@Composable
fun HachihiTheme(
    themeMode: ThemeMode = ThemeMode.DAY,
    content: @Composable () -> Unit
) {
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    val effective = if (themeMode == ThemeMode.SYSTEM) {
        if (systemDark) ThemeMode.NIGHT else ThemeMode.DAY
    } else resolveEffectiveTheme(themeMode)
    val scheme = when (effective) {
        ThemeMode.NIGHT -> NightScheme
        ThemeMode.DAWN -> DawnScheme
        ThemeMode.DUSK -> DuskScheme
        else -> DayScheme
    }
    val isDark = effective == ThemeMode.NIGHT

    CompositionLocalProvider(LocalIsDarkTheme provides isDark) {
        MaterialTheme(
            colorScheme = scheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
