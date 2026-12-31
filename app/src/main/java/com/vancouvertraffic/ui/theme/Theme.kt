package com.vancouvertraffic.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Pacific Northwest Coastal Palette
val PacificBlue = Color(0xFF0A5C7D)
val PacificBlueLight = Color(0xFF5BC0EB)
val EvergreenTeal = Color(0xFF0E9F6E)
val EvergreenTealLight = Color(0xFF34D399)
val AmberGold = Color(0xFFF59E0B)
val SignalRed = Color(0xFFDC2626)

private val LightColors = lightColorScheme(
    primary = PacificBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6EEF8),
    onPrimaryContainer = Color(0xFF042636),
    secondary = EvergreenTeal,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color(0xFF022C22),
    tertiary = AmberGold,
    onTertiary = Color(0xFF1F1600),
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF451A03),
    background = Color(0xFFF4F7FA),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE8EEF4),
    onSurfaceVariant = Color(0xFF475569),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = Color(0xFFF1F5F9),
    surfaceContainerHigh = Color(0xFFE2E8F0),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0)
)

private val DarkColors = darkColorScheme(
    primary = PacificBlueLight,
    onPrimary = Color(0xFF002536),
    primaryContainer = Color(0xFF0A435C),
    onPrimaryContainer = Color(0xFFD6EEF8),
    secondary = EvergreenTealLight,
    onSecondary = Color(0xFF002E20),
    secondaryContainer = Color(0xFF065F46),
    onSecondaryContainer = Color(0xFFD1FAE5),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF332100),
    tertiaryContainer = Color(0xFF78350F),
    onTertiaryContainer = Color(0xFFFEF3C7),
    background = Color(0xFF0B1117),
    onBackground = Color(0xFFE6EDF3),
    surface = Color(0xFF111922),
    onSurface = Color(0xFFE6EDF3),
    surfaceVariant = Color(0xFF1C2733),
    onSurfaceVariant = Color(0xFF94A3B8),
    surfaceContainerLowest = Color(0xFF0B1117),
    surfaceContainerLow = Color(0xFF111922),
    surfaceContainer = Color(0xFF16202B),
    surfaceContainerHigh = Color(0xFF1E2B39),
    outline = Color(0xFF334155),
    outlineVariant = Color(0xFF233040)
)

@Composable
fun VancouverTrafficTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = VancouverTypography,
        content = content
    )
}
