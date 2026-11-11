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
private val Oscuro = darkColorScheme(
    primary = Color(0xFFD7B59A), secondary = Color(0xFF8FD694),
    background = Color(0xFF17120E), surface = Color(0xFF241C16),
)

@Composable
fun FincaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Oscuro else Claro, content = content)
}
