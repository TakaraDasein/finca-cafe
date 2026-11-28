package com.efren.fincacafe.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Cafe = Color(0xFF6F4E37)
val Hoja = Color(0xFF2E7D32)
val Noche = Color(0xFF1F2233)
val LunaClara = Color(0xFFF5E9C8)
val LunaOscura = Color(0xFF2B2B3A)

private val Claro = lightColorScheme(
    primary = Cafe, secondary = Hoja,
    background = Color(0xFFF4EFE9), surface = Color.White,
)
/** Tema oscuro café: descansa la vista al sol y de noche. */
private val Oscuro = darkColorScheme(
    primary = Color(0xFFD7B59A), onPrimary = Color(0xFF2A1A0E),
    primaryContainer = Color(0xFF5A3F2B), onPrimaryContainer = Color(0xFFF3DFCE),
    secondary = Color(0xFF8FD694), onSecondary = Color(0xFF0F2A12),
    secondaryContainer = Color(0xFF3A3027), onSecondaryContainer = Color(0xFFEADBCB),
    tertiary = Color(0xFFE8C77A),
    background = Color(0xFF14100D), onBackground = Color(0xFFEDE3DA),
    surface = Color(0xFF14100D), onSurface = Color(0xFFEDE3DA),
    surfaceVariant = Color(0xFF2A221C), onSurfaceVariant = Color(0xFFCDBFB2),
    surfaceContainerLowest = Color(0xFF0F0C0A), surfaceContainerLow = Color(0xFF1C1612),
    surfaceContainer = Color(0xFF221B16), surfaceContainerHigh = Color(0xFF2A221C),
    surfaceContainerHighest = Color(0xFF332A23),
    outline = Color(0xFF7D6E62), outlineVariant = Color(0xFF4A3F36),
    error = Color(0xFFFFB4A6),
)

@Composable
fun FincaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Oscuro, content = content)
}
